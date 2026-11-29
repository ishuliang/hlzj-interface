package com.hjk.init.hems.hemsinterface.service.donghua.ai;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.hjk.init.hems.hemsinterface.util.DonghuaDictKeyUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map;
import java.util.Set;

/**
 * 规则兜底拆分：不依赖模型，保证「明细不遗漏」。
 *
 * <p>步骤：</p>
 * <ol>
 *   <li>组合名**只按英文逗号**切分成原子项名候选；切不出两段以上时，整名当一个原子项；</li>
 *   <li><b>优先查「历史 AI 拆分词典」</b>：同一科室 + 同一分组名历史上被模型分配过哪些明细，
 *       直接复用（比名称包含可靠得多）；</li>
 *   <li>词典没命中再按规范化名称「包含」匹配原子项名，**允许多命中全部加入**（合管项目语义）；</li>
 *   <li>一个都没命中的明细**归入第一个原子项**（业务要求不允许出现「未分类」）；</li>
 *   <li>兜底同样保证全覆盖：宁可不归类，也不丢明细。</li>
 * </ol>
 */
@Slf4j
@Component
public class FeeSplitRuleFallback {

    /** 组合名为空时的兜底原子项名（不会用于模型输出） */
    private static final String FALLBACK_ATOM = "未知收费项";

    /**
     * 简单同义词：明细名 → 可能归属的原子项名关键字（可在此扩展，无需改库）。
     * <p>key 用规范化后的明细名，value 为组合名中可能出现的原子项关键字。</p>
     */
    private static final Map<String, List<String>> SYNONYM = new LinkedHashMap<>();

    static {
        SYNONYM.put("碱性磷酸酶", CollUtil.newArrayList("肝功"));
        SYNONYM.put("γ谷氨酰基转移酶", CollUtil.newArrayList("肝功"));
        SYNONYM.put("前白蛋白", CollUtil.newArrayList("肝功"));
        SYNONYM.put("总胆汁酸", CollUtil.newArrayList("肝功"));
        SYNONYM.put("血糖", CollUtil.newArrayList("血糖", "肾功"));
        SYNONYM.put("尿素", CollUtil.newArrayList("肾功"));
        SYNONYM.put("肌酐", CollUtil.newArrayList("肾功"));
        SYNONYM.put("尿酸", CollUtil.newArrayList("肾功", "尿酸"));
        SYNONYM.put("同型半胱氨酸", CollUtil.newArrayList("同型半胱氨酸"));
    }

    /**
     * 按规则拆分。
     *
     * @param rawFeeName 报文组合收费项名
     * @param details    明细原始名称列表
     */
    public FeeSplitResult split(String rawFeeName, List<String> details) {
        return split(rawFeeName, details, null);
    }

    /**
     * 按规则拆分（可传入分组白名单，保证每个分组都能出现）。
     *
     * @param groups 组合名按英文逗号拆出的分组；为 null 时内部自行拆
     */
    public FeeSplitResult split(String rawFeeName, List<String> details, List<String> groups) {
        return split(rawFeeName, details, groups, null);
    }

    /**
     * 按规则拆分，优先复用「历史 AI 拆分词典」。
     *
     * @param learned 分组(规范化名) → 该分组历史上被模型分配过的明细(规范化名) 集合；
     *                为 null/空时退化为名称包含 + 同义词
     */
    public FeeSplitResult split(String rawFeeName, List<String> details, List<String> groups,
                                Map<String, Set<String>> learned) {
        List<String> names = new ArrayList<>();
        if (details != null) {
            for (String d : details) {
                if (StrUtil.isNotBlank(d)) {
                    names.add(d);
                }
            }
        }

        FeeSplitResult result = new FeeSplitResult();
        result.setSource("rule");
        result.setDetailKey(DonghuaDictKeyUtil.detailKey(names));
        result.setDetailCount(names.size());

        List<String> atomNames = CollUtil.isNotEmpty(groups)
                ? new ArrayList<>(groups) : DonghuaDictKeyUtil.splitByEnglishComma(rawFeeName);
        if (atomNames.isEmpty()) {
            atomNames.add(StrUtil.isBlank(rawFeeName) ? FALLBACK_ATOM : rawFeeName.trim());
        }

        // 明细 → 原子项（允许多命中）
        Map<String, List<String>> atomToDetails = new LinkedHashMap<>();
        for (String atom : atomNames) {
            atomToDetails.put(atom, new ArrayList<>());
        }
        // 组合名切不出多个原子项（如「钾、钠、氯、钙、二氧化碳结合力」）：整串当一个原子项，
        // 明细无需再匹配，直接全部归属，避免误入「未分类」
        if (atomNames.size() == 1) {
            atomToDetails.get(atomNames.get(0)).addAll(names);
            FeeSplitResult single = new FeeSplitResult();
            single.setSource("rule");
            single.setDetailKey(DonghuaDictKeyUtil.detailKey(names));
            single.setDetailCount(names.size());
            single.setAtoms(java.util.Collections.singletonList(
                    new FeeSplitAtom(atomNames.get(0), new ArrayList<>(names), 0)));
            single.setMultiAssignRate(java.math.BigDecimal.ZERO);
            single.setValid(true);
            single.setRemark("规则兜底(单一原子项)");
            return single;
        }
        List<String> unclassified = new ArrayList<>();

        int learnedHit = 0, containsHit = 0, synonymHit = 0;
        for (String detail : names) {
            String norm = DonghuaDictKeyUtil.normalizeName(detail);
            Set<String> hit = new LinkedHashSet<>();

            // ① 最高优先级：历史 AI 拆分词典（同科室 + 同分组名 → 该分组曾包含哪些明细）
            if (CollUtil.isNotEmpty(learned)) {
                for (String atom : atomNames) {
                    Set<String> members = learned.get(DonghuaDictKeyUtil.normalizeName(atom));
                    if (CollUtil.isNotEmpty(members) && members.contains(norm)) {
                        hit.add(atom);
                    }
                }
                if (!hit.isEmpty()) {
                    learnedHit++;
                }
            }

            // ② 名称包含
            if (hit.isEmpty()) {
                for (String atom : atomNames) {
                    String atomNorm = DonghuaDictKeyUtil.normalizeName(atom);
                    if (StrUtil.isNotBlank(atomNorm) && StrUtil.contains(norm, atomNorm)) {
                        hit.add(atom);
                    }
                }
                if (!hit.isEmpty()) {
                    containsHit++;
                }
            }

            // ③ 同义词
            if (hit.isEmpty()) {
                List<String> syn = SYNONYM.get(norm);
                if (syn != null) {
                    for (String atom : atomNames) {
                        String atomNorm = DonghuaDictKeyUtil.normalizeName(atom);
                        for (String s : syn) {
                            if (StrUtil.contains(atomNorm, s)) {
                                hit.add(atom);
                            }
                        }
                    }
                }
            }
            if (hit.isEmpty()) {
                unclassified.add(detail);
            } else {
                synonymHit += hit.isEmpty() ? 0 : 0;
                for (String atom : hit) {
                    atomToDetails.get(atom).add(detail);
                }
            }
        }

        // 未命中任何原子项的明细：优先填「还没分到明细的分组」，再退化为第一个原子项
        if (!unclassified.isEmpty()) {
            List<String> emptyGroups = new ArrayList<>();
            for (String atom : atomNames) {
                if (CollUtil.isEmpty(atomToDetails.get(atom))) {
                    emptyGroups.add(atom);
                }
            }
            for (String detail : unclassified) {
                String target = emptyGroups.isEmpty() ? atomNames.get(0) : emptyGroups.remove(0);
                atomToDetails.computeIfAbsent(target, k -> new ArrayList<>()).add(detail);
            }
            log.info("规则兜底：{} 项明细未匹配到明确原子项，已依次归入空分组/首个分组：{}",
                    unclassified.size(),
                    cn.hutool.core.util.StrUtil.maxLength(
                            cn.hutool.core.util.StrUtil.join(",", unclassified), 300));
            log.warn("规则兜底存在词典缺口（这些明细建议补进历史词典或 AI 重算）：{}", unclassified.size());
        }

        int sortNo = 0;
        log.info("规则兜底匹配统计：词典命中 {} 项，名称包含 {} 项，共 {} 项明细",
                learnedHit, containsHit + synonymHit, names.size());

        List<FeeSplitAtom> atoms = new ArrayList<>();
        for (Map.Entry<String, List<String>> e : atomToDetails.entrySet()) {
            if (CollUtil.isEmpty(e.getValue())) {
                continue;
            }
            atoms.add(new FeeSplitAtom(e.getKey(), e.getValue(), sortNo++));
        }
        result.setAtoms(atoms);
        result.setMultiAssignRate(calcMultiAssignRate(names.size(), atoms));
        result.setValid(true);
        result.setRemark("规则兜底");
        return result;
    }

    /** 多归属率 = (总归属次数 - 明细数) / 明细数 */
    public static java.math.BigDecimal calcMultiAssignRate(int detailCount, List<FeeSplitAtom> atoms) {
        if (detailCount <= 0) {
            return java.math.BigDecimal.ZERO;
        }
        int total = 0;
        for (FeeSplitAtom atom : atoms) {
            total += atom.getItems() == null ? 0 : atom.getItems().size();
        }
        int extra = Math.max(0, total - detailCount);
        return java.math.BigDecimal.valueOf(extra)
                .divide(java.math.BigDecimal.valueOf(detailCount), 4, java.math.RoundingMode.HALF_UP);
    }
}
