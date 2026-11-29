package com.hjk.init.hems.hemsinterface.service.donghua.ai;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.hjk.init.hems.hemsinterface.config.HospitalAiSplitProperties;
import com.hjk.init.hems.hemsinterface.domain.tr.DictAiFeeSplitItem;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictAiFeeSplitItemMapper;
import com.hjk.init.hems.hemsinterface.util.DonghuaDictKeyUtil;
import com.hjk.init.hems.hemsinterface.util.RedisUtil;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 收费项拆分服务：缓存 → 模型 → 校验 → 落表 → 规则兜底，全链路保证「明细不遗漏」。
 *
 * <p>读取顺序：JVM 本地缓存 → Redis → {@code DictAiFeeSplitItem}（单表持久映射）。
 * 三层都未命中才调用模型；模型失败/超时/校验不通过一律降级为 {@link FeeSplitRuleFallback}。</p>
 */
@Slf4j
@Service
public class AiFeeSplitService {

    private static final String REDIS_PREFIX = "donghua:aisplit:";
    private static final String LOCK_PREFIX = "donghua:aisplit:lock:";
    private static final String UNCLASSIFIED = "未分类";

    @Resource
    private HospitalAiSplitProperties properties;

    @Resource
    private AiPromptService aiPromptService;

    @Resource
    private AiFeeSplitClient aiFeeSplitClient;

    @Resource
    private FeeSplitRuleFallback feeSplitRuleFallback;

    @Resource
    private DictAiFeeSplitItemMapper dictAiFeeSplitItemMapper;

    @Resource
    private RedisUtil redisUtil;

    /** 直接用 Spring 的 RedisTemplate 做 SCAN 删 key（RedisUtil 没有按 pattern 删的方法） */
    @Resource(name = "redisTemplate")
    private org.springframework.data.redis.core.RedisTemplate<String, Object> redisTemplate;

    /** 历史拆分词典缓存 TTL（10 分钟） */
    private static final long LEARNED_CACHE_TTL_MS = 10 * 60 * 1000L;

    /** 历史拆分词典缓存条目 */
    private static class LearnedEntry {
        private Map<String, Set<String>> members;
        private long expireAt;
    }

    /** 历史拆分词典本地缓存：key = 科室|分组指纹 */
    private final Map<String, LearnedEntry> learnedCache = new ConcurrentHashMap<>();

    /** 本地缓存：key = 科室:detailKey */
    private final Map<String, LocalEntry> localCache = new ConcurrentHashMap<>();

    @Data
    private static class LocalEntry {
        private FeeSplitResult result;
        private long expireAt;
    }

    // ---------------------------------------------------------------------
    // 对外入口
    // ---------------------------------------------------------------------

    /**
     * 取组合收费项的拆分结果（永不返回 null；最差返回「整名当一个原子项」）。
     *
     * @param idDepart       科室ID
     * @param departName     科室名
     * @param rawFeeName     报文组合收费项名（itemDesc）
     * @param detailRawNames 该收费项下的明细名称（原始，含 ★/*）
     */
    public FeeSplitResult getSplit(Integer idDepart, String departName, String rawFeeName, List<String> detailRawNames) {
        return getSplit(idDepart, departName, rawFeeName, detailRawNames, null);
    }

    /**
     * 取拆分结果（带体检号，模型调用会记入 sys_interface_log.patient_code）。
     */
    public FeeSplitResult getSplit(Integer idDepart, String departName, String rawFeeName,
                                   List<String> detailRawNames, String patientCode) {
        List<String> details = detailRawNames == null ? new ArrayList<>() : detailRawNames;
        String detailKey = DonghuaDictKeyUtil.detailKey(details);

        // 单一收费项（组合名不含英文逗号）：不拆分、不调模型
        if (!DonghuaDictKeyUtil.needSplit(rawFeeName)) {
            return singleItem(rawFeeName, details);
        }

        // ① 本地缓存
        FeeSplitResult cached = fromLocal(idDepart, detailKey, details);
        if (cached != null) {
            return cached;
        }

        // 组合名按英文逗号拆出的「分组」：作为模型必须使用的原子项目名白名单
        List<String> groups = DonghuaDictKeyUtil.splitByEnglishComma(rawFeeName);

        // ② Redis
        cached = fromRedis(idDepart, detailKey, details);
        if (cached != null) {
            toLocal(idDepart, detailKey, cached);
            return cached;
        }

        // ③ 数据库映射表
        cached = fromDb(idDepart, detailKey, details);
        if (cached != null) {
            toLocal(idDepart, detailKey, cached);
            toRedis(idDepart, detailKey, cached);
            return cached;
        }

        // ④ 未命中：加锁后解析（防并发重复调用/重复写入）
        String lockKey = LOCK_PREFIX + idDepart + ":" + detailKey;
        boolean locked = false;
        try {
            locked = redisUtil.setIfAbsent(lockKey, "1", 30);
            if (!locked) {
                // 拿不到锁：直接走规则兜底，避免阻塞导入
                log.info("AI拆分未取得锁，走规则兜底：dept={}, fee={}", idDepart, rawFeeName);
                return feeSplitRuleFallback.split(rawFeeName, details);
            }
            // 双检
            cached = fromDb(idDepart, detailKey, details);
            if (cached != null) {
                toLocal(idDepart, detailKey, cached);
                return cached;
            }
            FeeSplitResult result = resolveByAiOrRule(idDepart, departName, rawFeeName, details, detailKey, groups, patientCode);
            saveToDb(idDepart, rawFeeName, details, result);
            toLocal(idDepart, detailKey, result);
            toRedis(idDepart, detailKey, result);
            return result;
        } finally {
            if (locked) {
                try {
                    redisUtil.del(lockKey);
                } catch (Exception ignore) {
                    // 忽略
                }
            }
        }
    }

    /**
     * 强制重算一个组合（绕过三级缓存，直接调模型），成功则覆盖映射表。
     *
     * <p>用途：把历史上因模型不可用而降级成 {@code Source=rule} 的组合升级为 AI 结果。
     * 只有模型给出合法且通过校验的结果才覆盖，否则保留原 rule 行（不会把 rule 覆盖成 rule）。</p>
     *
     * @return true=已升级为 ai；false=未升级（模型不可用/校验不通过/单一项目）
     */
    public boolean recompute(Integer idDepart, String departName, String rawFeeName, List<String> details) {
        if (idDepart == null || StrUtil.isBlank(rawFeeName) || CollUtil.isEmpty(details)) {
            return false;
        }
        if (!DonghuaDictKeyUtil.needSplit(rawFeeName)) {
            return false;   // 单一收费项不需要拆分，保持原样
        }
        String detailKey = DonghuaDictKeyUtil.detailKey(details);
        List<String> groups = DonghuaDictKeyUtil.splitByEnglishComma(rawFeeName);

        // 与导入路径共用同一把锁：避免升级任务和导入并发写同一组合（saveToDb 是先删后插）
        String lockKey = LOCK_PREFIX + idDepart + ":" + detailKey;
        boolean locked = false;
        try {
            locked = redisUtil.setIfAbsent(lockKey, "1", 60);
        } catch (Exception ignore) {
            // Redis 不可用时不阻塞升级
            locked = true;
        }
        if (!locked) {
            log.info("rule→ai 升级未取得锁（导入正在处理同一组合），本轮跳过：dept={}, key={}", idDepart, detailKey);
            return false;
        }
        try {
            FeeSplitResult result;
            try {
                result = resolveByAiOrRule(idDepart, departName, rawFeeName, details, detailKey, groups, null);
            } catch (Exception e) {
                log.warn("重算组合失败（保留原结果）：dept={}, fee={}, {}", idDepart,
                        StrUtil.maxLength(rawFeeName, 60), e.getMessage());
                return false;
            }
            if (result == null || !"ai".equals(result.getSource())) {
                return false;   // 仍降级为规则，不覆盖
            }
            // 重建出来的指纹必须与目标组合一致，否则会写错 key、原 rule 行永远升不掉
            if (!StrUtil.equals(detailKey, result.getDetailKey())) {
                log.warn("升级指纹不一致，跳过：dept={}, expect={}, actual={}", idDepart, detailKey, result.getDetailKey());
                return false;
            }
            saveToDb(idDepart, rawFeeName, details, result);
            toLocal(idDepart, detailKey, result);
            toRedis(idDepart, detailKey, result);
            return true;
        } finally {
            try {
                redisUtil.del(lockKey);
            } catch (Exception ignore) {
                // 忽略
            }
        }
    }

    /**
     * 清理拆分缓存（管理接口用）。
     *
     * @param idDepart 科室ID；null 表示全部
     * @param scope    local / redis / db / all（默认 all）
     * @return 各层清理条数
     */
    public java.util.Map<String, Object> evictCache(Integer idDepart, String scope) {
        String s = StrUtil.blankToDefault(scope, "all").toLowerCase();
        java.util.Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("departId", idDepart);
        result.put("scope", s);
        if ("local".equals(s) || "all".equals(s)) {
            result.put("localCleared", clearLocal(idDepart));
        }
        if ("redis".equals(s) || "all".equals(s)) {
            result.put("redisCleared", clearRedis(idDepart));
        }
        if ("db".equals(s) || "all".equals(s)) {
            result.put("dbCleared", clearDb(idDepart));
        }
        log.warn("清理AI拆分缓存：{}", result);
        return result;
    }

    /** 兼容旧调用：只清本地缓存 */
    public int evictCache(Integer idDepart) {
        Object n = evictCache(idDepart, "local").get("localCleared");
        return n == null ? 0 : (Integer) n;
    }

    /** 清本地 JVM 缓存 */
    private int clearLocal(Integer idDepart) {
        String prefix = idDepart == null ? "" : idDepart + ":";
        List<String> toRemove = new ArrayList<>();
        for (String key : localCache.keySet()) {
            if (idDepart == null || key.startsWith(prefix)) {
                toRemove.add(key);
            }
        }
        for (String key : toRemove) {
            localCache.remove(key);
        }
        return toRemove.size();
    }

    /** 用 SCAN 清 Redis 缓存（避免 KEYS 阻塞） */
    private int clearRedis(Integer idDepart) {
        String pattern = REDIS_PREFIX + (idDepart == null ? "" : idDepart + ":") + "*";
        final Set<String> keys = new java.util.LinkedHashSet<>();
        try {
            redisTemplate.execute((org.springframework.data.redis.core.RedisCallback<Object>) connection -> {
                try (org.springframework.data.redis.core.Cursor<byte[]> cursor = connection.scan(
                        org.springframework.data.redis.core.ScanOptions.scanOptions()
                                .match(pattern).count(500).build())) {
                    while (cursor.hasNext()) {
                        keys.add(new String(cursor.next(), java.nio.charset.StandardCharsets.UTF_8));
                    }
                } catch (java.io.IOException e) {
                    throw new IllegalStateException("scan redis keys failed: " + e.getMessage(), e);
                }
                return null;
            });
            if (keys.isEmpty()) {
                return 0;
            }
            Long n = redisTemplate.delete(keys);
            return n == null ? 0 : n.intValue();
        } catch (Exception e) {
            log.error("清理AI拆分Redis缓存失败（pattern={}）：{}", pattern, e.getMessage());
            return -1;
        }
    }

    /** 清 DB 映射表（清掉后下次导入会重新走 AI/规则生成） */
    private int clearDb(Integer idDepart) {
        try {
            Example example = new Example(DictAiFeeSplitItem.class);
            if (idDepart == null) {
                example.createCriteria().andGreaterThan("id", 0L);
            } else {
                example.createCriteria().andEqualTo("idDepart", idDepart);
            }
            return dictAiFeeSplitItemMapper.deleteByExample(example);
        } catch (Exception e) {
            log.error("清理AI拆分映射表失败：{}", e.getMessage());
            return -1;
        }
    }

    // ---------------------------------------------------------------------
    // AI / 规则 决策
    // ---------------------------------------------------------------------

    private FeeSplitResult resolveByAiOrRule(Integer idDepart, String departName, String rawFeeName,
                                             List<String> details, String detailKey, List<String> groups,
                                             String patientCode) {
        if (!properties.isEnabled() || aiFeeSplitClient.isCircuitOpen()) {
            return persistableRuleResult(idDepart, rawFeeName, details, groups, "AI未启用或熔断中");
        }

        AiPromptService.Prompt prompt = aiPromptService.getActivePrompt();
        Map<String, String> vars = new LinkedHashMap<>();
        vars.put("departName", StrUtil.nullToEmpty(departName));
        vars.put("rawFeeName", StrUtil.nullToEmpty(rawFeeName));
        vars.put("detailsJson", JSON.toJSONString(details));
        vars.put("detailCount", String.valueOf(details.size()));
        vars.put("groupsJson", JSON.toJSONString(groups));
        String userContent = aiPromptService.render(prompt.getUserTemplate(), vars);
        // 无论模板是否带 {groupsJson}，都在末尾强制附加分组白名单：
        // 让模型只做「明细 → 分组」的分配，而不是自己决定怎么切分组合名
        userContent = userContent + "\n\n分组（原子项目名必须且只能从下列分组中选取；每个分组都要输出，且至少分配 1 个明细）：\n"
                + JSON.toJSONString(groups);

        long start = System.currentTimeMillis();
        String content = aiFeeSplitClient.chat(prompt.getSystemPrompt(), userContent, patientCode);
        int cost = (int) (System.currentTimeMillis() - start);

        FeeSplitResult result = content == null ? null : parseContent(content, details);
        String invalidReason = result == null ? "模型无有效输出" : validate(result, details, groups);

        if (invalidReason != null) {
            // 修复重试一次：把错误原因回喂
            log.warn("AI拆分结果不合法（{}），发起修复重试：dept={}, fee={}", invalidReason, idDepart, rawFeeName);
            String fixUser = userContent + "\n\n上一次输出因以下原因不可用：" + invalidReason
                    + "\n请重新输出，严格满足：分组清单里的每个收费项都必须单独出现（不能合并），"
                    + "每个明细至少出现一次，不得出现未给出的明细或分组，unassigned 必须为空，只输出 JSON。";
            long fixStart = System.currentTimeMillis();
            String fixed = aiFeeSplitClient.chat(prompt.getSystemPrompt(), fixUser, patientCode);
            int fixCost = (int) (System.currentTimeMillis() - fixStart);
            FeeSplitResult fixedResult = fixed == null ? null : parseContent(fixed, details);
            String stillInvalid = fixedResult == null ? "模型无有效输出" : validate(fixedResult, details, groups);
            if (stillInvalid == null) {
                fixedResult.setSource("ai");
                fixedResult.setPromptVersion(prompt.getVersion());
                fixedResult.setModel(properties.getModel());
                fixedResult.setLatencyMs(cost + fixCost);
                return checkOverAssign(idDepart, fixedResult, rawFeeName, details, groups);
            }
            log.warn("AI拆分修复后仍不合法（{}），降级规则兜底：fee={}", stillInvalid, rawFeeName);
            return persistableRuleResult(idDepart, rawFeeName, details, groups, "AI输出不合法：" + stillInvalid);
        }

        result.setSource("ai");
        result.setPromptVersion(prompt.getVersion());
        result.setModel(properties.getModel());
        result.setLatencyMs(cost);
        return checkOverAssign(idDepart, result, rawFeeName, details, groups);
    }

    /** 多归属率过高视为过度归属，降级为规则结果 */
    private FeeSplitResult checkOverAssign(Integer idDepart, FeeSplitResult result, String rawFeeName,
                                           List<String> details, List<String> groups) {
        BigDecimal rate = result.getMultiAssignRate() == null ? BigDecimal.ZERO : result.getMultiAssignRate();
        if (rate.doubleValue() > properties.getMaxMultiAssignRate()) {
            log.warn("AI拆分多归属率过高({})，降级规则兜底：fee={}", rate, rawFeeName);
            return persistableRuleResult(idDepart, rawFeeName, details, groups, "多归属率过高：" + rate);
        }
        return result;
    }

    private FeeSplitResult persistableRuleResult(Integer idDepart, String rawFeeName, List<String> details,
                                                 List<String> groups, String reason) {
        // 规则兜底前，先复用「历史 AI 拆分词典」：同科室 + 同分组名 → 历史上模型给它分过哪些明细
        Map<String, Set<String>> learned = null;
        try {
            learned = loadLearnedMembers(idDepart, groups);
        } catch (Exception e) {
            log.warn("加载历史拆分词典失败（忽略，退化为名称匹配）：{}", e.getMessage());
        }
        FeeSplitResult r = feeSplitRuleFallback.split(rawFeeName, details, groups, learned);
        r.setRemark(reason);
        return r;
    }

    private FeeSplitResult singleItem(String rawFeeName, List<String> details) {
        FeeSplitResult r = new FeeSplitResult();
        r.setSource("rule");
        r.setDetailKey(DonghuaDictKeyUtil.detailKey(details));
        r.setDetailCount(details.size());
        String atomName = StrUtil.isBlank(rawFeeName) ? "未知收费项" : rawFeeName.trim();
        r.setAtoms(Collections.singletonList(new FeeSplitAtom(atomName, details, 0)));
        r.setMultiAssignRate(BigDecimal.ZERO);
        r.setRemark("单一项目直通");
        return r;
    }

    // ---------------------------------------------------------------------
    // 解析与校验
    // ---------------------------------------------------------------------

    /** 解析模型 content（容忍 ```json 包裹与前后噪声） */
    FeeSplitResult parseContent(String content, List<String> details) {
        String text = content.trim();
        int fence = text.indexOf("```");
        if (fence >= 0) {
            int nl = text.indexOf('\n', fence);
            int end = text.lastIndexOf("```");
            if (nl > 0 && end > nl) {
                text = text.substring(nl + 1, end);
            }
        }
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start < 0 || end <= start) {
            return null;
        }
        JSONObject obj;
        try {
            obj = JSON.parseObject(text.substring(start, end + 1));
        } catch (Exception e) {
            return null;
        }
        JSONArray feeItems = obj.getJSONArray("feeItems");
        if (feeItems == null) {
            return null;
        }
        List<FeeSplitAtom> atoms = new ArrayList<>();
        int sortNo = 0;
        for (int i = 0; i < feeItems.size(); i++) {
            JSONObject item = feeItems.getJSONObject(i);
            if (item == null) {
                continue;
            }
            String name = item.getString("name");
            JSONArray items = item.getJSONArray("items");
            List<String> list = new ArrayList<>();
            if (items != null) {
                for (int j = 0; j < items.size(); j++) {
                    String s = items.getString(j);
                    if (StrUtil.isNotBlank(s)) {
                        list.add(s);
                    }
                }
            }
            if (StrUtil.isBlank(name) || list.isEmpty()) {
                continue;
            }
            atoms.add(new FeeSplitAtom(name.trim(), list, sortNo++));
        }
        // 注意：unassigned 不再并成「未分类」原子项——业务要求必须全部归类，
        // 这里只记录下来，由 validate 判为不合法（触发修复重试 → 规则兜底）
        JSONArray unassignedArr = obj.getJSONArray("unassigned");
        List<String> unassigned = new ArrayList<>();
        if (unassignedArr != null) {
            for (int i = 0; i < unassignedArr.size(); i++) {
                String s = unassignedArr.getString(i);
                if (StrUtil.isNotBlank(s)) {
                    unassigned.add(s);
                }
            }
        }

        FeeSplitResult r = new FeeSplitResult();
        r.setAtoms(atoms);
        r.setUnassigned(unassigned);
        r.setDetailCount(details.size());
        r.setDetailKey(DonghuaDictKeyUtil.detailKey(details));
        r.setMultiAssignRate(FeeSplitRuleFallback.calcMultiAssignRate(details.size(), atoms));
        return r;
    }

    /**
     * 校验：全覆盖 + 无虚构 + 名称非空。
     *
     * @return null 表示通过；否则返回不通过原因
     */
    String validate(FeeSplitResult result, List<String> details) {
        return validate(result, details, null);
    }

    /**
     * 校验：全覆盖 + 无虚构 + 无 unassigned + **分组齐全**（当 groups 非空时）。
     *
     * @param groups 组合名按英文逗号拆出的原子项目白名单；为 null 时跳过分组校验
     */
    String validate(FeeSplitResult result, List<String> details, List<String> groups) {
        if (result == null || CollUtil.isEmpty(result.getAtoms())) {
            return "没有拆分出任何原子项目";
        }
        // 业务硬要求：每个明细都必须归入具体收费项，不允许 unassigned / 「未分类」
        if (result.hasUnassigned()) {
            return "存在未归类明细（不允许 unassigned）："
                    + StrUtil.maxLength(StrUtil.join(",", result.getUnassigned()), 200);
        }
        for (FeeSplitAtom atom : result.getAtoms()) {
            if (UNCLASSIFIED.equals(atom.getName())) {
                return "出现「未分类」原子项目（不允许，必须归入具体收费项）";
            }
        }
        // 分组校验：分组清单由代码按英文逗号拆好，模型只能使用这些名字，且一个都不能少
        if (CollUtil.isNotEmpty(groups)) {
            Set<String> groupKeys = new LinkedHashSet<>();
            Map<String, String> keyToGroup = new LinkedHashMap<>();
            for (String g : groups) {
                String k = DonghuaDictKeyUtil.normalizeName(g);
                if (StrUtil.isNotBlank(k)) {
                    groupKeys.add(k);
                    keyToGroup.putIfAbsent(k, g);
                }
            }
            Set<String> atomKeys = new LinkedHashSet<>();
            for (FeeSplitAtom atom : result.getAtoms()) {
                atomKeys.add(DonghuaDictKeyUtil.normalizeName(atom.getName()));
            }
            List<String> missingGroups = new ArrayList<>();
            for (String k : groupKeys) {
                if (!atomKeys.contains(k)) {
                    missingGroups.add(keyToGroup.get(k));
                }
            }
            if (!missingGroups.isEmpty()) {
                return "缺少分组（这些收费项没有被单独分出来）：" + StrUtil.join(",", missingGroups);
            }
            List<String> extraGroups = new ArrayList<>();
            for (FeeSplitAtom atom : result.getAtoms()) {
                if (!groupKeys.contains(DonghuaDictKeyUtil.normalizeName(atom.getName()))) {
                    extraGroups.add(atom.getName());
                }
            }
            if (!extraGroups.isEmpty()) {
                return "出现了分组清单之外的原子项目：" + StrUtil.join(",", extraGroups);
            }
            for (FeeSplitAtom atom : result.getAtoms()) {
                if (CollUtil.isEmpty(atom.getItems())) {
                    return "分组没有分配到任何明细：" + atom.getName();
                }
            }
        }
        Set<String> expected = new LinkedHashSet<>();
        for (String d : details) {
            expected.add(DonghuaDictKeyUtil.normalizeName(d));
        }
        Set<String> got = new LinkedHashSet<>();
        for (FeeSplitAtom atom : result.getAtoms()) {
            if (StrUtil.isBlank(atom.getName())) {
                return "存在空的原子项目名";
            }
            if (atom.getName().length() > 100) {
                return "原子项目名过长：" + atom.getName();
            }
            for (String item : atom.getItems()) {
                got.add(DonghuaDictKeyUtil.normalizeName(item));
            }
        }
        List<String> missing = new ArrayList<>();
        for (String e : expected) {
            if (!got.contains(e)) {
                missing.add(e);
            }
        }
        if (!missing.isEmpty()) {
            return "遗漏明细：" + StrUtil.join(",", missing);
        }
        List<String> extra = new ArrayList<>();
        for (String g : got) {
            if (!expected.contains(g)) {
                extra.add(g);
            }
        }
        if (!extra.isEmpty()) {
            return "出现未提供的明细：" + StrUtil.join(",", extra);
        }
        return null;
    }

    /**
     * 缓存/映射表读出来之后必须做的校验（三层缓存统一走这里）：
     *
     * <ul>
     *   <li><b>少了</b>：缓存里的明细没有覆盖本次输入的全部明细 → 返回 null，按未命中处理，
     *       重新走 AI/规则生成（否则会漏检查项）</li>
     *   <li><b>多了</b>：缓存里有本次输入中不存在的明细 → 直接丢弃，只保留实际明细，
     *       入库时以本次报文的检查项为准，不插多余数据</li>
     *   <li><b>重复</b>：同一原子项内同一明细重复出现 → 去重</li>
     * </ul>
     *
     * @return 校验（并裁剪）后的结果；明细覆盖不全时返回 null
     */
    FeeSplitResult sanitizeForInput(FeeSplitResult r, List<String> details, String where) {
        if (r == null || CollUtil.isEmpty(r.getAtoms())) {
            log.warn("{} 命中的拆分结果为空，按未命中处理", where);
            return null;
        }
        for (FeeSplitAtom atom : r.getAtoms()) {
            if (UNCLASSIFIED.equals(atom.getName())) {
                log.warn("{} 命中的拆分结果含「未分类」原子项（业务不允许），按未命中处理，将重新生成", where);
                return null;
            }
        }
        Set<String> expected = new LinkedHashSet<>();
        for (String d : details) {
            expected.add(DonghuaDictKeyUtil.normalizeName(d));
        }

        List<FeeSplitAtom> kept = new ArrayList<>();
        Set<String> covered = new LinkedHashSet<>();
        List<String> dropped = new ArrayList<>();
        for (FeeSplitAtom atom : r.getAtoms()) {
            List<String> items = new ArrayList<>();
            Set<String> seenInAtom = new LinkedHashSet<>();
            for (String item : atom.getItems()) {
                String norm = DonghuaDictKeyUtil.normalizeName(item);
                if (!expected.contains(norm)) {
                    dropped.add(item);
                    continue;
                }
                if (!seenInAtom.add(norm)) {
                    continue;
                }
                items.add(item);
                covered.add(norm);
            }
            if (!items.isEmpty()) {
                kept.add(new FeeSplitAtom(atom.getName(), items, atom.getSortNo()));
            }
        }

        if (!dropped.isEmpty()) {
            log.warn("{} 命中的拆分结果含本次报文之外的明细 {} 项，已丢弃（以实际检查项为准）：{}",
                    where, dropped.size(), StrUtil.maxLength(StrUtil.join(",", dropped), 300));
        }

        List<String> missing = new ArrayList<>();
        for (String e : expected) {
            if (!covered.contains(e)) {
                missing.add(e);
            }
        }
        if (!missing.isEmpty()) {
            log.warn("{} 命中的拆分结果缺少本次报文中的明细 {} 项（{}），按未命中处理，将重新生成",
                    where, missing.size(), StrUtil.maxLength(StrUtil.join(",", missing), 300));
            return null;
        }
        if (kept.isEmpty()) {
            return null;
        }

        r.setAtoms(kept);
        r.setDetailCount(details.size());
        r.setDetailKey(DonghuaDictKeyUtil.detailKey(details));
        r.setMultiAssignRate(FeeSplitRuleFallback.calcMultiAssignRate(details.size(), kept));
        return r;
    }

    // ---------------------------------------------------------------------
    // 缓存：本地 / Redis / DB
    // ---------------------------------------------------------------------

    private String cacheKey(Integer idDepart, String detailKey) {
        return idDepart + ":" + detailKey;
    }

    private FeeSplitResult fromLocal(Integer idDepart, String detailKey, List<String> details) {
        LocalEntry e = localCache.get(cacheKey(idDepart, detailKey));
        if (e == null) {
            return null;
        }
        if (e.getExpireAt() < System.currentTimeMillis()) {
            localCache.remove(cacheKey(idDepart, detailKey));
            return null;
        }
        FeeSplitResult checked = sanitizeForInput(e.getResult(), details, "本地缓存");
        if (checked == null) {
            localCache.remove(cacheKey(idDepart, detailKey));
        }
        return checked;
    }

    private void toLocal(Integer idDepart, String detailKey, FeeSplitResult result) {
        if (localCache.size() > 5000) {
            localCache.clear();
        }
        LocalEntry e = new LocalEntry();
        e.setResult(result);
        e.setExpireAt(System.currentTimeMillis() + properties.getLocalCacheTtlSeconds() * 1000L);
        localCache.put(cacheKey(idDepart, detailKey), e);
    }

    private FeeSplitResult fromRedis(Integer idDepart, String detailKey, List<String> details) {
        try {
            Object o = redisUtil.get(REDIS_PREFIX + cacheKey(idDepart, detailKey));
            if (o == null) {
                return null;
            }
            JSONObject json = JSON.parseObject(String.valueOf(o));
            FeeSplitResult cached = sanitizeForInput(fromJson(json), details, "Redis缓存");
            if (cached == null) {
                redisUtil.del(REDIS_PREFIX + cacheKey(idDepart, detailKey));
            }
            return cached;
        } catch (Exception e) {
            log.warn("读取AI拆分Redis缓存失败：{}", e.getMessage());
            return null;
        }
    }

    private void toRedis(Integer idDepart, String detailKey, FeeSplitResult result) {
        try {
            redisUtil.set(REDIS_PREFIX + cacheKey(idDepart, detailKey), toJson(result).toJSONString(),
                    properties.getRedisCacheTtlSeconds());
        } catch (Exception e) {
            log.warn("写入AI拆分Redis缓存失败：{}", e.getMessage());
        }
    }

    /**
     * 从映射表读取，并做完整性校验：映射里的明细必须覆盖本次输入明细，且行数不少于明细数。
     * 不完整（半写入/脏数据）视为未命中。
     */
    private FeeSplitResult fromDb(Integer idDepart, String detailKey, List<String> details) {
        try {
            Example example = new Example(DictAiFeeSplitItem.class);
            example.createCriteria()
                    .andEqualTo("idDepart", idDepart)
                    .andEqualTo("detailKey", detailKey)
                    .andEqualTo("isValid", 1);
            example.setOrderByClause("SortNo ASC, ID ASC");
            List<DictAiFeeSplitItem> rows = dictAiFeeSplitItemMapper.selectByExample(example);
            if (CollUtil.isEmpty(rows)) {
                return null;
            }
            Set<String> expected = new LinkedHashSet<>();
            for (String d : details) {
                expected.add(DonghuaDictKeyUtil.normalizeName(d));
            }
            Set<String> got = new LinkedHashSet<>();
            for (DictAiFeeSplitItem row : rows) {
                got.add(row.getDetailName());
            }
            List<String> missing = new ArrayList<>();
            for (String e : expected) {
                if (!got.contains(e)) {
                    missing.add(e);
                }
            }
            if (!missing.isEmpty()) {
                log.warn("AI拆分映射不完整（缺少{}项），按未命中处理：dept={}, key={}", missing.size(), idDepart, detailKey);
                return null;
            }

            Map<String, FeeSplitAtom> atomMap = new LinkedHashMap<>();
            List<String> extraRowDetails = new ArrayList<>();
            for (DictAiFeeSplitItem row : rows) {
                if (row.getDetailName() != null && !expected.contains(row.getDetailName())) {
                    // 映射表里存在本次报文之外的明细（历史脏数据/半写入），记下来待清理
                    extraRowDetails.add(row.getDetailName());
                    continue;
                }
                FeeSplitAtom atom = atomMap.computeIfAbsent(row.getAtomName(),
                        k -> new FeeSplitAtom(k, new ArrayList<>(), row.getSortNo() == null ? 0 : row.getSortNo()));
                atom.getItems().add(StrUtil.isBlank(row.getDetailRawName()) ? row.getDetailName() : row.getDetailRawName());
            }
            List<FeeSplitAtom> atoms = new ArrayList<>(atomMap.values());
            atoms.sort((a, b) -> Integer.compare(a.getSortNo(), b.getSortNo()));

            FeeSplitResult r = new FeeSplitResult();
            r.setAtoms(atoms);
            r.setDetailKey(detailKey);
            r.setDetailCount(details.size());
            r.setSource(rows.get(0).getSource());
            r.setPromptVersion(rows.get(0).getPromptVersion());
            r.setModel(rows.get(0).getModel());
            r.setMultiAssignRate(rows.get(0).getMultiAssignRate());
            r.setLatencyMs(rows.get(0).getLatencyMs() == null ? 0 : rows.get(0).getLatencyMs());
            r.setRemark("命中映射表");

            // 统一校验：少了 → null（重新生成）；多了 → 丢弃（以本次实际检查项为准）
            FeeSplitResult checked = sanitizeForInput(r, details, "映射表");
            if (checked != null && !extraRowDetails.isEmpty()) {
                cleanExtraRows(idDepart, detailKey, expected);
            }
            return checked;
        } catch (Exception e) {
            log.warn("读取AI拆分映射表失败：{}", e.getMessage());
            return null;
        }
    }

    /**
     * 清理映射表里「不属于当前组合」的多余明细行，保证映射与该 DetailKey 一致。
     */
    private void cleanExtraRows(Integer idDepart, String detailKey, Set<String> expected) {
        try {
            Example example = new Example(DictAiFeeSplitItem.class);
            example.createCriteria().andEqualTo("idDepart", idDepart).andEqualTo("detailKey", detailKey);
            List<DictAiFeeSplitItem> rows = dictAiFeeSplitItemMapper.selectByExample(example);
            int deleted = 0;
            for (DictAiFeeSplitItem row : rows) {
                if (row.getDetailName() != null && !expected.contains(row.getDetailName())) {
                    deleted += dictAiFeeSplitItemMapper.deleteByPrimaryKey(row.getId());
                }
            }
            if (deleted > 0) {
                log.warn("已清理映射表中不属于该组合的多余明细 {} 行：dept={}, key={}", deleted, idDepart, detailKey);
            }
        } catch (Exception e) {
            log.warn("清理映射表多余明细失败（忽略）：{}", e.getMessage());
        }
    }

    /** 写入映射表：先删同组合旧数据再整批插入（单表 + 唯一键，天然幂等） */
    private void saveToDb(Integer idDepart, String rawFeeName, List<String> details, FeeSplitResult result) {
        try {
            Example del = new Example(DictAiFeeSplitItem.class);
            del.createCriteria().andEqualTo("idDepart", idDepart).andEqualTo("detailKey", result.getDetailKey());
            dictAiFeeSplitItemMapper.deleteByExample(del);

            Set<String> seen = new LinkedHashSet<>();
            for (FeeSplitAtom atom : result.getAtoms()) {
                for (String item : atom.getItems()) {
                    String norm = DonghuaDictKeyUtil.normalizeName(item);
                    boolean primary = seen.add(norm);
                    DictAiFeeSplitItem row = new DictAiFeeSplitItem();
                    row.setIdDepart(idDepart);
                    row.setDetailKey(result.getDetailKey());
                    row.setRawFeeName(StrUtil.maxLength(rawFeeName, 500));
                    row.setDetailCount(details.size());
                    row.setAtomName(StrUtil.maxLength(atom.getName(), 250));
                    row.setDetailName(StrUtil.maxLength(norm, 250));
                    row.setDetailRawName(StrUtil.maxLength(item, 250));
                    row.setSortNo(atom.getSortNo());
                    row.setIsPrimary(primary ? 1 : 0);
                    row.setSource(StrUtil.blankToDefault(result.getSource(), "rule"));
                    row.setPromptVersion(result.getPromptVersion());
                    row.setModel(result.getModel());
                    row.setMultiAssignRate(result.getMultiAssignRate());
                    row.setIsValid(1);
                    row.setLatencyMs(result.getLatencyMs());
                    row.setHitCount(0);
                    dictAiFeeSplitItemMapper.insertSelective(row);
                }
            }
            log.info("AI拆分映射已落库：dept={}, fee={}, atoms={}, details={}, source={}",
                    idDepart, StrUtil.maxLength(rawFeeName, 80), result.getAtoms().size(), details.size(), result.getSource());
        } catch (Exception e) {
            log.error("写入AI拆分映射表失败（不影响导入）：{}", e.getMessage(), e);
        }
    }

    // ---------------------------------------------------------------------
    // JSON 序列化（Redis 缓存用）
    // ---------------------------------------------------------------------

    private JSONObject toJson(FeeSplitResult r) {
        JSONObject o = new JSONObject();
        o.put("detailKey", r.getDetailKey());
        o.put("detailCount", r.getDetailCount());
        o.put("source", r.getSource());
        o.put("promptVersion", r.getPromptVersion());
        o.put("model", r.getModel());
        o.put("latencyMs", r.getLatencyMs());
        o.put("multiAssignRate", r.getMultiAssignRate());
        JSONArray arr = new JSONArray();
        for (FeeSplitAtom a : r.getAtoms()) {
            JSONObject ao = new JSONObject();
            ao.put("name", a.getName());
            ao.put("sortNo", a.getSortNo());
            ao.put("items", a.getItems());
            arr.add(ao);
        }
        o.put("atoms", arr);
        return o;
    }

    private FeeSplitResult fromJson(JSONObject o) {
        if (o == null) {
            return null;
        }
        FeeSplitResult r = new FeeSplitResult();
        r.setDetailKey(o.getString("detailKey"));
        r.setDetailCount(o.getIntValue("detailCount"));
        r.setSource(o.getString("source"));
        r.setPromptVersion(o.getString("promptVersion"));
        r.setModel(o.getString("model"));
        r.setLatencyMs(o.getIntValue("latencyMs"));
        r.setMultiAssignRate(o.getBigDecimal("multiAssignRate"));
        JSONArray arr = o.getJSONArray("atoms");
        List<FeeSplitAtom> atoms = new ArrayList<>();
        if (arr != null) {
            for (int i = 0; i < arr.size(); i++) {
                JSONObject ao = arr.getJSONObject(i);
                FeeSplitAtom a = new FeeSplitAtom();
                a.setName(ao.getString("name"));
                a.setSortNo(ao.getIntValue("sortNo"));
                List<String> items = new ArrayList<>();
                JSONArray ia = ao.getJSONArray("items");
                if (ia != null) {
                    for (int j = 0; j < ia.size(); j++) {
                        items.add(ia.getString(j));
                    }
                }
                a.setItems(items);
                atoms.add(a);
            }
        }
        r.setAtoms(atoms);
        r.setRemark("命中Redis缓存");
        return r;
    }

    /**
     * 从历史 AI 拆分结果里学习「分组 → 明细」词典。
     *
     * <p>只学 {@code Source='ai'} 的行（规则兜底的结果本身不可靠，不能用来学习）。
     * 一个明细可能同时属于多个分组（合管项目），所以按分组聚合成 {@code Map<分组, Set<明细>>}。</p>
     *
     * @param groups 本次组合名拆出的分组（未规范化也可以，内部会规范化匹配）
     */
    Map<String, Set<String>> loadLearnedMembers(Integer idDepart, List<String> groups) {
        Map<String, Set<String>> learned = new java.util.LinkedHashMap<>();
        if (CollUtil.isEmpty(groups)) {
            return learned;
        }
        // 本地缓存：同一科室 + 同一批分组，10 分钟内复用（规则兜底可能连续触发）
        String cacheKey = idDepart + "|" + DonghuaDictKeyUtil.detailKey(groups);
        LearnedEntry cached = learnedCache.get(cacheKey);
        if (cached != null && cached.expireAt > System.currentTimeMillis()) {
            return cached.members;
        }
        Example example = new Example(DictAiFeeSplitItem.class);
        example.createCriteria()
                .andEqualTo("idDepart", idDepart)
                .andIn("atomName", groups)
                .andEqualTo("source", "ai")
                .andEqualTo("isValid", 1);
        List<DictAiFeeSplitItem> rows = dictAiFeeSplitItemMapper.selectByExample(example);
        for (DictAiFeeSplitItem row : rows) {
            if (StrUtil.isBlank(row.getAtomName()) || StrUtil.isBlank(row.getDetailName())) {
                continue;
            }
            learned.computeIfAbsent(DonghuaDictKeyUtil.normalizeName(row.getAtomName()),
                    k -> new LinkedHashSet<>()).add(row.getDetailName());
        }
        if (!learned.isEmpty()) {
            LearnedEntry entry = new LearnedEntry();
            entry.members = new java.util.LinkedHashMap<>(learned);
            entry.expireAt = System.currentTimeMillis() + LEARNED_CACHE_TTL_MS;
            learnedCache.put(cacheKey, entry);
            log.debug("历史拆分词典加载完成：dept={}，{} 个分组，明细样本 {} 条",
                    idDepart, learned.size(), learned.values().stream().mapToInt(Set::size).sum());
        }
        return learned;
    }

    /** 供测试/排查：查看本地缓存大小 */
    public int localCacheSize() {
        return localCache.size();
    }

    /** 供测试/排查：映射表行数（可按科室） */
    public int dbMappingCount(Integer idDepart) {
        try {
            Example example = new Example(DictAiFeeSplitItem.class);
            if (idDepart == null) {
                example.createCriteria().andGreaterThan("id", 0L);
            } else {
                example.createCriteria().andEqualTo("idDepart", idDepart);
            }
            return dictAiFeeSplitItemMapper.selectCountByExample(example);
        } catch (Exception e) {
            log.warn("统计映射表行数失败：{}", e.getMessage());
            return -1;
        }
    }
}
