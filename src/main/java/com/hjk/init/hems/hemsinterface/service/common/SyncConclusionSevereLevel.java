package com.hjk.init.hems.hemsinterface.service.common;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.hjk.init.hems.hemsinterface.domain.dto.ConclusionSevereLevelSyncDTO;
import com.hjk.init.hems.hemsinterface.domain.tr.DictConclusion;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictConclusionMapper;
import com.hjk.init.hems.hemsinterface.mapper.wj.common.SyncExamDataMapper;
import com.hjk.init.hems.hemsinterface.service.AbstractSyncDictConclusion;
import com.hjk.init.hems.hemsinterface.util.SevereLevelConverter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 将wj体软结论库的重症级别同步到tr智能主检结论库。
 * <p>
 * 该同步只更新tr的ID_SevereLevel，不新增结论，也不修改结论的其他字段。
 * </p>
 */
@Slf4j
@Component("commonSyncConclusionSevereLevel")
@ConditionalOnProperty(name = "spring.datasource.wj.enabled", havingValue = "true", matchIfMissing = true)
public class SyncConclusionSevereLevel extends AbstractSyncDictConclusion {

    private static final int UNMATCHED_SAMPLE_SIZE = 20;

    @Resource
    private SyncExamDataMapper syncExamDataMapper;

    @Resource
    private DictConclusionMapper dictConclusionMapper;

    @Override
    public void execute() {
        long start = System.currentTimeMillis();
        List<ConclusionSevereLevelSyncDTO> sourceList = syncExamDataMapper.queryConclusionSevereLevelList();
        if (CollUtil.isEmpty(sourceList)) {
            log.info("结论重症级别同步结束：wj有效结论为空，耗时={}ms", System.currentTimeMillis() - start);
            return;
        }

        int invalidSourceCount = 0;
        Map<String, Integer> intelligentLevelByConclusionName = new HashMap<>();
        for (ConclusionSevereLevelSyncDTO source : sourceList) {
            String conclusionName = normalizeConclusionName(source.getConclusionName());
            Integer physicalLevel = source.getPhysicalSevereLevel();
            if (StrUtil.isBlank(conclusionName) || physicalLevel == null || physicalLevel < 1 || physicalLevel > 6) {
                invalidSourceCount++;
                continue;
            }

            int intelligentLevel = SevereLevelConverter.physicalToIntelligent(physicalLevel);
            // SQL已经按结论名聚合；此处保留合并逻辑，防止异常重复数据导致覆盖方向错误。
            intelligentLevelByConclusionName.merge(conclusionName, intelligentLevel, Math::min);
        }

        if (intelligentLevelByConclusionName.isEmpty()) {
            log.warn("结论重症级别同步结束：wj数据全部无效，源数据数={}，耗时={}ms",
                    sourceList.size(), System.currentTimeMillis() - start);
            return;
        }

        List<DictConclusion> trConclusionList = dictConclusionMapper.selectAll();
        List<DictConclusion> updateList = new ArrayList<>();
        Set<String> matchedSourceNames = new HashSet<>();
        int matchedTrCount = 0;
        int unchangedCount = 0;

        for (DictConclusion trConclusion : trConclusionList) {
            String conclusionName = normalizeConclusionName(trConclusion.getConclusionName());
            Integer targetLevel = intelligentLevelByConclusionName.get(conclusionName);
            if (targetLevel == null) {
                continue;
            }

            matchedSourceNames.add(conclusionName);
            matchedTrCount++;
            if (Objects.equals(trConclusion.getIdSeverelevel(), targetLevel)) {
                unchangedCount++;
                continue;
            }

            // 只设置主键和重症级别，确保更新SQL不会修改其他字段。
            DictConclusion update = new DictConclusion();
            update.setIdConclusion(trConclusion.getIdConclusion());
            update.setIdSeverelevel(targetLevel);
            updateList.add(update);
        }

        batchUpdateDictConclusionSevereLevels(updateList);

        List<String> unmatchedSamples = intelligentLevelByConclusionName.keySet().stream()
                .filter(name -> !matchedSourceNames.contains(name))
                .limit(UNMATCHED_SAMPLE_SIZE)
                .collect(Collectors.toList());
        int unmatchedSourceCount = intelligentLevelByConclusionName.size() - matchedSourceNames.size();

        log.info("结论重症级别同步完成：wj源数据={}，wj有效结论={}，wj无效数据={}，tr结论={}，"
                        + "tr匹配记录={}，等级未变化={}，实际更新={}，wj未匹配结论={}，未匹配示例={}，耗时={}ms",
                sourceList.size(), intelligentLevelByConclusionName.size(), invalidSourceCount,
                trConclusionList.size(), matchedTrCount, unchangedCount, updateList.size(),
                unmatchedSourceCount, unmatchedSamples, System.currentTimeMillis() - start);
    }

    private String normalizeConclusionName(String conclusionName) {
        return StrUtil.trim(conclusionName);
    }
}
