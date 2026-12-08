package com.hjk.init.hems.hemsinterface.service.tianrui.impl;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.hjk.init.hems.hemsinterface.domain.bo.InitialInspectionRejectionRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.InitialInspectionRejectionResponse;
import com.hjk.init.hems.hemsinterface.domain.dto.VocaPatientDangerValueDTO;
import com.hjk.init.hems.hemsinterface.domain.tr.SysInterfaceLog;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatient;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientDangerValue;
import com.hjk.init.hems.hemsinterface.domain.wj.WjViewDangerValue;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocaPatientDangerValueMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocapatientMapper;
import com.hjk.init.hems.hemsinterface.mapper.wj.tianrui.WjViewDangerValueMapper;
import com.hjk.init.hems.hemsinterface.service.SysInterfaceLogService;
import com.hjk.init.hems.hemsinterface.service.tianrui.DangerValueService;
import com.hjk.init.hems.hemsinterface.util.DateUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.logging.log4j.util.Strings;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import java.util.HashMap;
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
@Service("tianruiDangerValueServiceImpl")
public class DangerValueServiceImpl implements DangerValueService {
    @Resource
    private VocaPatientDangerValueMapper vocaPatientDangerValueMapper;

    @Resource(name = "tianruiWjViewDangerValueMapper")
    private WjViewDangerValueMapper wjViewDangerValueMapper;
    @Resource
    private VocapatientMapper vocapatientMapper;
    @Resource
    private SysInterfaceLogService sysInterfaceLogService;

    @Override
    public boolean getAndSaveDangerValue(Integer idpatient, String patientThirdCode) {
        if (Objects.isNull(idpatient) || Strings.isBlank(patientThirdCode)) {
            return false;
        }

        List<VocaPatientDangerValueDTO> dtos = Lists.newArrayList();
        List<WjViewDangerValue> wjViewDangerValues = Lists.newArrayList();
        try {
            Example wjExample = new Example(WjViewDangerValue.class);
            wjExample.createCriteria().andEqualTo("idPatient", patientThirdCode);
            wjViewDangerValues = wjViewDangerValueMapper.selectByExample(wjExample);
            log.info("天瑞危急值记录{}条，{}", wjViewDangerValues.size(), wjViewDangerValues);
        } catch (Exception e) {
            log.error("读取天瑞视图出错！{}", e.getMessage());
            return false;
        }

        for (WjViewDangerValue wjViewDangerValue : wjViewDangerValues) {
            dtos.add(VocaPatientDangerValueDTO.builder()
                    .idPatient(idpatient)
                    .departName(wjViewDangerValue.getDepartName())
                    .dangerDescription(wjViewDangerValue.getDangerDescription())
                    .suggest(wjViewDangerValue.getSuggest())
                    .dangerValue(1)
                    .creator("sync")
                    .createTime(wjViewDangerValue.getCreateTime())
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

    /**
     * 执行天瑞初检拒审打回到分科的存储
     * @param request
     * @return
     */
    @Override
    public InitialInspectionRejectionResponse initialInspectionRejection(InitialInspectionRejectionRequest request) {
        if (Objects.isNull(request)
                || Objects.isNull(request.getIdPatient())
                || Strings.isBlank(request.getDepartIds())
                || Strings.isBlank(request.getRefuseDoctorId())) {
            log.error("参数错误！request：{}", request);
            return null;
        }

        Example example = new Example(VocaPatient.class);
        example.createCriteria().andEqualTo("idPatient", request.getIdPatient());
        List<VocaPatient> vocaPatients = vocapatientMapper.selectByExample(example);
        if (CollectionUtils.isEmpty(vocaPatients)){
            log.info("未查询到体检患者");
            return null;
        }
        VocaPatient vocaPatient = vocaPatients.get(0);
        InitialInspectionRejectionResponse response = new InitialInspectionRejectionResponse();
        response.setIdPatient(request.getIdPatient());
        HashMap<String, Object> map = Maps.newHashMap();
        map.put("popFlag", String.valueOf(request.getPopFlag()));
        map.put("idPatient", vocaPatient.getPatientCode());
        map.put("departIds", request.getDepartIds());
        map.put("refuseReason", request.getRefuseReason());
        map.put("refuseDoctorId", request.getRefuseDoctorId());
        map.put("status",null);
        map.put("message",null);
        SysInterfaceLog sysInterfaceLog = sysInterfaceLogService.insertLog(vocaPatient.getPatientCode(), "SP_HM_HMHIS_JSCZ00", "打回分科", JSON.toJSONString(map), "");
        try {
            wjViewDangerValueMapper.initialInspectionRejection(map);
            if (Objects.isNull(map.get("status")) || Integer.parseInt(map.get("status").toString()) != 1) {
                throw new Exception("执行存储过程失败");
            }
            response.setStatus(Integer.parseInt(map.get("status").toString()));
            response.setMessage(map.get("message") != null ? map.get("message").toString() : "");
            log.info("执行存储过程成功：{}", map);

        } catch (Exception e) {
            log.error("执行存储过程失败，{}", map);
            log.error("", e);
            sysInterfaceLogService.updateLogError(sysInterfaceLog, e);
            return null;
        }
        String returnMsg = StrUtil.format("打回分科响应: status={}, message={}", map.get("status"), map.get("message"));
        sysInterfaceLog.setReturnMsg(returnMsg);
        sysInterfaceLogService.updateLog(sysInterfaceLog);
        return response;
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


    private boolean doBatchUpdate(List<VocaPatientDangerValue> entities) {
        int i = vocaPatientDangerValueMapper.batchUpdate(entities);
        if (i < 1) {
            throw new RuntimeException("批量更新失败");
        }
        return true;
    }
}
