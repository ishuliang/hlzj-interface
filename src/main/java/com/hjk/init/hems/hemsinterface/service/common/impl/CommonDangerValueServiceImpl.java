package com.hjk.init.hems.hemsinterface.service.common.impl;

import com.google.common.collect.Lists;
import com.hjk.init.hems.hemsinterface.domain.dto.VocaPatientDangerValueDTO;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientDangerValue;
import com.hjk.init.hems.hemsinterface.domain.wj.WjViewDangerValueCommon;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocaPatientDangerValueMapper;
import com.hjk.init.hems.hemsinterface.mapper.wj.common.WjViewDangerValueMapper;
import com.hjk.init.hems.hemsinterface.service.common.CommonDangerValueService;
import com.hjk.init.hems.hemsinterface.util.DateUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.logging.log4j.util.Strings;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * @Description:
 * @Project sync-questionnaire
 * @Copyright 2024 浙江禾连网络科技有限公司 All rights reserved.
 * @Author helian
 * @Date 2024/5/29 10:46
 * @Version V1.0
 */
@Slf4j
@ConditionalOnProperty(name = "spring.datasource.wj.enabled", havingValue = "true", matchIfMissing = true)
@Service("commonDangerValueService")
public class CommonDangerValueServiceImpl implements CommonDangerValueService {
    @Resource
    private VocaPatientDangerValueMapper vocaPatientDangerValueMapper;

    @Resource
    private WjViewDangerValueMapper wjViewDangerValueMapper;

    @Override
    public boolean getAndSaveDangerValue(Integer idpatient, String patientThirdCode) {
        if (Objects.isNull(idpatient) || Strings.isBlank(patientThirdCode)) {
            return false;
        }

        List<VocaPatientDangerValueDTO> dtos = Lists.newArrayList();
        List<WjViewDangerValueCommon> wjViewDangerValues = Lists.newArrayList();
        try {
            Example example = new Example(WjViewDangerValueCommon.class);
            example.createCriteria().andEqualTo("patientCode", patientThirdCode);
            wjViewDangerValues = wjViewDangerValueMapper.selectByExample(example);
            log.info("危急值记录{}条，{}", wjViewDangerValues.size(), wjViewDangerValues);
        } catch (Exception e) {
            log.error("读取危急值视图出错！{}", e.getMessage());
            return false;
        }

        for (WjViewDangerValueCommon wjViewDangerValue : wjViewDangerValues) {
            dtos.add(VocaPatientDangerValueDTO.builder()
                    .idPatient(idpatient)
                    .departName(wjViewDangerValue.getDepartName())
                    .examItemName(wjViewDangerValue.getExamItemName())
                    .dangerDescription(wjViewDangerValue.getDangerDescription())
                    .suggest("")
                    .abnormalType(wjViewDangerValue.getAbnormalType())
                    .creator("sync")
                    .createTime(DateUtil.getNowTime())
                    .updater("sync")
                    .updateTime(DateUtil.getNowTime())
                    .isDeleted(0)
                    .build());
        }
        if (!CollectionUtils.isEmpty(dtos)) {
            return batchInsert(dtos);
        }
        return true;
    }

    @Override
    public boolean batchInsert(List<VocaPatientDangerValueDTO> dtos) {
        boolean res = true;
        if (CollectionUtils.isEmpty(dtos)) {
            return true;
        }
        List<VocaPatientDangerValue> entities = VocaPatientDangerValue.dtos2Entities(dtos);
        for (VocaPatientDangerValue entity : entities) {
            entity.setCreator("管理员");
            entity.setCreateTime(DateUtil.getNowTime());
        }
        for (List<VocaPatientDangerValue> each : Lists.partition(entities, 30)) {
            try {
                res = doBatchInsert(each);
            } catch (Exception e) {
                log.error("批量插入失败", e);
                res = false;
            }
        }
        return res;
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean doBatchInsert(List<VocaPatientDangerValue> each) {
        int i = vocaPatientDangerValueMapper.batchInsert(each);
        if (i != each.size()) {
            throw new RuntimeException("批量插入失败");
        }
        return true;
    }


    @Override
    public boolean batchUpdate(List<VocaPatientDangerValueDTO> dtos) {
        boolean res = true;
        if (CollectionUtils.isEmpty(dtos)) {
            return true;
        }
        List<VocaPatientDangerValue> entities = VocaPatientDangerValue.dtos2Entities(dtos);
        for (VocaPatientDangerValue entity : entities) {
            entity.setUpdater("管理员");
            entity.setUpdateTime(DateUtil.getNowTime());
        }
        for (List<VocaPatientDangerValue> each : Lists.partition(entities, 30)) {
            try {
                res = doBatchUpdate(each);
            } catch (Exception e) {
                log.error("批量更新失败", e);
                res = false;
            }
        }
        return res;
    }

    @Override
    public boolean batchDelete(List<VocaPatientDangerValueDTO> dtos) {
        boolean res = true;
        if (CollectionUtils.isEmpty(dtos)) {
            return true;
        }
        List<VocaPatientDangerValue> entities = VocaPatientDangerValue.dtos2Entities(dtos);
        for (VocaPatientDangerValue entity : entities) {
            entity.setIsDeleted(1);
            entity.setUpdater("管理员");
            entity.setUpdateTime(DateUtil.getNowTime());
        }
        for (List<VocaPatientDangerValue> each : Lists.partition(entities, 30)) {
            try {
                res = doBatchUpdate(each);
            } catch (Exception e) {
                log.error("批量删除失败", e);
                res = false;
            }
        }
        return res;
    }

    @Transactional(rollbackFor = Exception.class)
    private boolean doBatchUpdate(List<VocaPatientDangerValue> entities) {
        int i = vocaPatientDangerValueMapper.batchUpdate(entities);
        if (i < 1) {
            throw new RuntimeException("批量更新失败");
        }
        return true;
    }
}
