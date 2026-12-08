package com.hjk.init.hems.hemsinterface.service.common;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.google.common.collect.Lists;
import com.hjk.init.hems.hemsinterface.domain.dto.SyncConclusionDetailDTO;
import com.hjk.init.hems.hemsinterface.domain.tr.DictConclusion;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictConclusionMapper;
import com.hjk.init.hems.hemsinterface.mapper.wj.common.SyncExamDataMapper;
import com.hjk.init.hems.hemsinterface.service.AbstractSyncDictConclusion;
import com.hjk.init.hems.hemsinterface.util.DateUtil8;
import com.hjk.init.hems.hemsinterface.util.Py;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2025-01-07 09:30
 */
@Slf4j
@ConditionalOnProperty(name = "spring.datasource.wj.enabled", havingValue = "true", matchIfMissing = true)
@Component("commonSyncConclusionDict")
public class SyncConclusionDict extends AbstractSyncDictConclusion {

    @Resource
    private DictConclusionMapper dictConclusionMapper;

    @Resource
    private SyncExamDataMapper syncExamDataMapper;

    @Resource
    private CommonConclusionService commonConclusionService;

    @Resource
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;

    // 操作人信息
    Integer operateId = -2;
    String operateName = "智能主检";
    private final String SEVERLEVELMODE = "越高越严重";
    private final Integer MAXLEVEL = 7;

    @Override
    public void execute() {

        log.info("智能主检同步字典结论");

        // 查询体软字典结论信息
        List<SyncConclusionDetailDTO> physicalDictConclusionList = getPhysicalDictConclusion();

        // 保存或更新字典结论
        saveOrUpdateDictConclusion(physicalDictConclusionList);
    }

    /**
     * 获取体软字典结论
     */
    private List<SyncConclusionDetailDTO> getPhysicalDictConclusion() {
        List<SyncConclusionDetailDTO> dictConclusionList = syncExamDataMapper.queryConclusionDictList();
        if (CollUtil.isEmpty(dictConclusionList)) {
            return new ArrayList<>();
        }
        return dictConclusionList;
    }

    /**
     * 保存或更新字典结论
     */
    private void saveOrUpdateDictConclusion(List<SyncConclusionDetailDTO> physicalDictConclusionList) {

        // 查询主检系统所有结论
        Map<String, List<DictConclusion>> dictConclusionMap = getDictConclusionMap();

        List<DictConclusion> updateDictConclusions = new ArrayList<>();
        List<DictConclusion> insertDictConclusions = new ArrayList<>();
        Set<String> suggestSet = new HashSet<>();
        for (SyncConclusionDetailDTO syncConclusionDetailDTO : physicalDictConclusionList) {

            if (StrUtil.isBlank(syncConclusionDetailDTO.getConclusionName())) {
                if (StrUtil.isNotBlank(syncConclusionDetailDTO.getConclusionSuggest())) {
                    suggestSet.add(syncConclusionDetailDTO.getConclusionName());
                }
                continue;
            }

            List<DictConclusion> oldDictConclusions = dictConclusionMap
                    .get(syncConclusionDetailDTO.getConclusionName() + "-" + syncConclusionDetailDTO.getConclusionSuggest());
            if (CollUtil.isNotEmpty(oldDictConclusions)) {
                // 添加更新结论集合
                updateDictConclusion(syncConclusionDetailDTO, oldDictConclusions);
                updateDictConclusions.addAll(oldDictConclusions);
            } else {
                // 添加新增结论集合
                insertDictConclusion(syncConclusionDetailDTO, insertDictConclusions);
            }
        }
        log.info("更新结论数量：{}",updateDictConclusions.size());
        log.info("新增结论数量：{}",insertDictConclusions.size());
        log.info("结论名为空的建议, {}", suggestSet);
        // 批量更新
        if (CollUtil.isNotEmpty(updateDictConclusions)) {
            List<List<DictConclusion>> partitionUpdateDictConclusions = Lists.partition(updateDictConclusions, 20);
            for (List<DictConclusion> updateDictConclusions1 : partitionUpdateDictConclusions) {
                dictConclusionMapper.updateBatch(updateDictConclusions1);
            }
        }
        // 批量插入
        if (CollUtil.isNotEmpty(insertDictConclusions)) {
            for (List<DictConclusion> dictConclusions : Lists.partition(insertDictConclusions, 200)) {
                dictConclusionMapper.insertList(dictConclusions);
            }
        }

    }

    /**
     * 获取字典结论map key:结论名称+建议 value:结论集合
     * @return
     */
    protected Map<String, List<DictConclusion>> getDictConclusionMap() {
        Example example = new Example(DictConclusion.class);
        List<DictConclusion> dictConclusions = dictConclusionMapper.selectByExample(example);
        Map<String, List<DictConclusion>> dictConclusionMap = dictConclusions.stream()
                .filter(dictConclusion -> StrUtil.isNotBlank(dictConclusion.getConclusionName()))
                .collect(Collectors.groupingBy(item -> item.getConclusionName() + "-" + item.getSuggest()));
        return dictConclusionMap;
    }

    /**
     * 插入字典结论
     * @param syncConclusionDetailDTO
     * @param insertDictConclusions
     */
    private void insertDictConclusion(SyncConclusionDetailDTO syncConclusionDetailDTO, List<DictConclusion> insertDictConclusions) {
        DictConclusion dictConclusion = new DictConclusion();
        dictConclusion.setConclusionName(syncConclusionDetailDTO.getConclusionName());
        dictConclusion.setSuggest(syncConclusionDetailDTO.getConclusionSuggest());
        dictConclusion.setSuggestPinyin(Py.codeOf(dictConclusion.getSuggest()));
        dictConclusion.setThirdIdConclusion(syncConclusionDetailDTO.getConclusionCode());
        dictConclusion.setIsMergelevel(0d);
        dictConclusion.setIdOperate(operateId);
        dictConclusion.setOperatename(operateName);
        dictConclusion.setOperatetime(DateUtil8.getNowTime_EN());
        dictConclusion.setIsMaster(1);
        dictConclusion.setBriefcode(Py.codeOf(syncConclusionDetailDTO.getConclusionName()));
        dictConclusion.setNote("同步新增数据");
        dictConclusion.setIsState("1");
        dictConclusion.setHospital("智能主检");
        dictConclusion.setAnalysis(syncConclusionDetailDTO.getConclusionExplain());
        dictConclusion.setConclusionType(syncConclusionDetailDTO.getAdvType());
        if (SEVERLEVELMODE.equals("越低越严重")) {
            Integer priority = Objects.isNull(syncConclusionDetailDTO.getPriority()) ? MAXLEVEL : syncConclusionDetailDTO.getPriority();
            dictConclusion.setIdSeverelevel(priority);
        } else {
            Integer priority = Objects.isNull(syncConclusionDetailDTO.getPriority()) ? 1 : syncConclusionDetailDTO.getPriority();
            dictConclusion.setIdSeverelevel(MAXLEVEL - priority);
        }
        dictConclusion.setMatchPriority(5);

        insertDictConclusions.add(dictConclusion);
    }

    private void updateDictConclusion(SyncConclusionDetailDTO syncConclusionDetailDTO, List<DictConclusion> oldDictConclusions) {

        for (DictConclusion oldDictConclusion : oldDictConclusions) {
            oldDictConclusion.setThirdIdConclusion(syncConclusionDetailDTO.getConclusionCode());
            oldDictConclusion.setNote("同步更新数据");
            oldDictConclusion.setHospital("智能主检");
            oldDictConclusion.setOperatename(operateName);
            oldDictConclusion.setConclusionType(syncConclusionDetailDTO.getAdvType());
            if (SEVERLEVELMODE.equals("越低越严重")) {
                Integer priority = Objects.isNull(syncConclusionDetailDTO.getPriority()) ? MAXLEVEL : syncConclusionDetailDTO.getPriority();
                oldDictConclusion.setIdSeverelevel(priority);
            } else {
                Integer priority = Objects.isNull(syncConclusionDetailDTO.getPriority()) ? 1 : syncConclusionDetailDTO.getPriority();
                oldDictConclusion.setIdSeverelevel(MAXLEVEL - priority);
            }
            oldDictConclusion.setOperatetime(DateUtil8.getNowTime_EN());
        }
    }
}
