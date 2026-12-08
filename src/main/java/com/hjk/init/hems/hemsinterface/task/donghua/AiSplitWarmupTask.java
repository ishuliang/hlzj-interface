package com.hjk.init.hems.hemsinterface.task.donghua;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.hjk.init.hems.hemsinterface.config.HospitalAiSplitProperties;
import com.hjk.init.hems.hemsinterface.domain.dto.ai.DictAiFeeSplitRuleGroup;
import com.hjk.init.hems.hemsinterface.domain.tr.DictAiFeeSplitItem;
import com.hjk.init.hems.hemsinterface.domain.tr.DictDepart;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictAiFeeSplitItemMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictDepartMapper;
import com.hjk.init.hems.hemsinterface.service.donghua.ai.AiFeeSplitService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 收费项拆分「rule → ai」升级任务。
 *
 * <p><b>数据源只有 {@code DictAiFeeSplitItem} 映射表，不读取任何业务表。</b>
 * 原因：导入链路里 {@code getSplit} 一定先于业务行写入执行，未命中时会把结果落库，
 * 所以「带 FeeItemGroup 的业务行」天然都已存在于映射表；
 * 反过来扫业务表既挖不出新组合，也正是 2026-11-10 生产 OOM 的根因（全表加载）。</p>
 *
 * <p>本任务做的事：把历史上因模型超时/熔断而降级为 {@code Source=rule} 的组合，
 * 用同一份映射行的明细重新调一次模型；只有拿到合法且通过校验的 AI 结果才覆盖，
 * 失败则原样保留（不会把 rule 覆盖成 rule）。</p>
 *
 * <p>边界控制：</p>
 * <ul>
 *   <li>按「科室 + 组合指纹」聚合，不按行扫</li>
 *   <li>ID 游标 + 每轮限量（{@code warmup-batch-size}），到表尾归零</li>
 *   <li>升级成功后该组合 Source 变 ai，下一轮自然不再命中</li>
 *   <li>上一轮未结束则跳过；异常（含 OOM）记录后继续下一轮</li>
 * </ul>
 */
@Slf4j
@Component
@EnableScheduling
@ConditionalOnProperty(name = "hospital.ai.split.warmup-enabled", havingValue = "true")
public class AiSplitWarmupTask {

    /** 防止上一轮未结束又触发 */
    private final AtomicBoolean running = new AtomicBoolean(false);

    /** 行ID游标：每轮从上一轮结束位置继续 */
    private volatile long cursor = 0L;

    @Resource
    private DictAiFeeSplitItemMapper dictAiFeeSplitItemMapper;

    @Resource
    private DictDepartMapper dictDepartMapper;

    @Resource
    private AiFeeSplitService aiFeeSplitService;

    @Resource
    private HospitalAiSplitProperties properties;

    /**
     * 按配置的 cron 执行（默认每 10 分钟）。
     */
    @Scheduled(cron = "${hospital.ai.split.warmup-cron:0 0/10 * * * ?}")
    public void warmup() {
        // 配置开启
        if (!properties.isEnabled() || !properties.isWarmupEnabled()) {
            return;
        }
        if (!properties.isUpgradeRuleEnabled()) {
            log.debug("rule→ai 升级未启用（upgrade-rule-enabled=false），跳过");
            return;
        }
        if (!running.compareAndSet(false, true)) {
            log.warn("收费项 rule→ai 升级任务上一轮尚未结束，本轮跳过");
            return;
        }
        try {
            doUpgrade();
        } catch (Throwable t) {
            // OOM 是 Error，catch(Exception) 抓不到
            log.error("收费项 rule→ai 升级任务异常：{}", t.getMessage(), t);
        } finally {
            running.set(false);
        }
    }

    /**
     * 扫描映射表里的 rule 组合并尝试升级为 ai。
     *
     * @return 本轮成功升级的组合数
     */
    public int doUpgrade() {
        int batchSize = Math.max(1, properties.getWarmupBatchSize());

        // 只查映射表：按「科室 + 组合指纹」聚合出 Source=rule 的组合，游标分页，一次最多 batchSize 组
        List<DictAiFeeSplitRuleGroup> groups = dictAiFeeSplitItemMapper.selectRuleGroups(cursor, batchSize);
        if (CollUtil.isEmpty(groups)) {
            cursor = 0L;   // 到表尾，下一轮从头再扫一轮
            return 0;
        }
        long lastMinId = groups.get(groups.size() - 1).getMinId() == null
                ? cursor : groups.get(groups.size() - 1).getMinId();
        cursor = groups.size() < batchSize ? 0L : lastMinId;

        int upgraded = 0, skipped = 0;
        for (DictAiFeeSplitRuleGroup group : groups) {
            if (group == null || group.getIdDepart() == null || StrUtil.isBlank(group.getDetailKey())) {
                continue;
            }
            List<String> details = loadDetails(group.getIdDepart(), group.getDetailKey());
            if (CollUtil.isEmpty(details)) {
                log.warn("映射表 rule 组合缺少明细行，跳过：dept={}, key={}", group.getIdDepart(), group.getDetailKey());
                skipped++;
                continue;
            }
            // 明细指纹必须与目标组合一致（不同组合名可能共用同一 DetailKey，名字与明细会错配）
            String actualKey = com.hjk.init.hems.hemsinterface.util.DonghuaDictKeyUtil.detailKey(details);
            if (!StrUtil.equals(actualKey, group.getDetailKey())) {
                log.warn("映射行明细与组合指纹不一致，跳过：dept={}, expect={}, actual={}",
                        group.getIdDepart(), group.getDetailKey(), actualKey);
                skipped++;
                continue;
            }
            String departName = loadDepartName(group.getIdDepart());
            boolean ok;
            try {
                ok = aiFeeSplitService.recompute(group.getIdDepart(), departName, group.getRawFeeName(), details);
            } catch (Exception e) {
                log.warn("rule→ai 升级异常（保留原结果）：dept={}, fee={}, {}",
                        group.getIdDepart(), StrUtil.maxLength(group.getRawFeeName(), 60), e.getMessage());
                ok = false;
            }
            if (ok) {
                upgraded++;
            } else {
                skipped++;
            }
        }
        if (upgraded > 0 || skipped > 0) {
            log.info("收费项 rule→ai 升级完成：本轮扫描 {} 组，升级 {} 组，未升级 {} 组（游标 -> {}）",
                    groups.size(), upgraded, skipped, cursor);
        }
        return upgraded;
    }

    /** 从映射表重建该组合的明细列表（优先用报文原始名，保证与首次拆分输入一致） */
    private List<String> loadDetails(Integer idDepart, String detailKey) {
        Example example = new Example(DictAiFeeSplitItem.class);
        example.createCriteria()
                .andEqualTo("idDepart", idDepart)
                .andEqualTo("detailKey", detailKey)
                .andEqualTo("isValid", 1);
        example.setOrderByClause("SortNo ASC, ID ASC");
        List<DictAiFeeSplitItem> rows = dictAiFeeSplitItemMapper.selectByExample(example);
        Set<String> details = new LinkedHashSet<>();
        for (DictAiFeeSplitItem row : rows) {
            if (row == null) {
                continue;
            }
            String name = StrUtil.isNotBlank(row.getDetailRawName()) ? row.getDetailRawName() : row.getDetailName();
            if (StrUtil.isNotBlank(name)) {
                details.add(name);
            }
        }
        return new ArrayList<>(details);
    }

    /** 取科室名（字典表，非业务表）；拿不到返回 null，不影响拆分 */
    private String loadDepartName(Integer idDepart) {
        try {
            DictDepart depart = dictDepartMapper.selectByPrimaryKey(idDepart);
            return depart == null ? null : depart.getDepartName();
        } catch (Exception e) {
            log.debug("取科室名失败（忽略）：idDepart={}, {}", idDepart, e.getMessage());
            return null;
        }
    }
}
