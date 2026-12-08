package com.hjk.init.hems.hemsinterface.service.common.impl;

import com.hjk.init.hems.hemsinterface.exceptions.MyBusinessException;
import com.hjk.init.hems.hemsinterface.mapper.wj.WjVocapatientMapper;
import com.hjk.init.hems.hemsinterface.service.common.ReportPreviewPatientService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.annotation.Resource;
import java.util.List;

@Slf4j
@Service("commonReportPreviewPatientService")
@ConditionalOnProperty(name = "spring.datasource.wj.enabled", havingValue = "true", matchIfMissing = true)
public class ReportPreviewPatientServiceImpl implements ReportPreviewPatientService {

    @Resource
    private WjVocapatientMapper wjVocapatientMapper;

    @Override
    public String findThirdPatientId(String patientCode) {
        if (!StringUtils.hasText(patientCode)) {
            throw new MyBusinessException(-1, "patientCode不能为空");
        }
        List<Integer> patientIds = wjVocapatientMapper.selectIdPatientsByPatientCode(patientCode.trim());
        if (patientIds == null || patientIds.isEmpty()) {
            log.warn("未查询到报告预览患者映射, patientCode={}", patientCode);
            throw new MyBusinessException(-1, "未查询到报告预览患者映射：" + patientCode);
        }
        if (patientIds.size() > 1) {
            log.warn("报告预览患者映射不唯一, patientCode={}, count={}", patientCode, patientIds.size());
            throw new MyBusinessException(-1, "报告预览患者映射不唯一：" + patientCode);
        }
        return String.valueOf(patientIds.get(0));
    }
}
