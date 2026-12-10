package com.hjk.init.hems.hemsinterface.service.shijitan.kangping;

import com.alibaba.fastjson.JSON;
import cn.hutool.core.util.NumberUtil;
import com.hjk.init.hems.hemsinterface.domain.bo.ConclusionAndSuggest;
import com.hjk.init.hems.hemsinterface.domain.bo.DeptInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.DeptItemCheckUrl;
import com.hjk.init.hems.hemsinterface.domain.bo.ExamItemInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.FeeItemInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.HealthGuidance;
import com.hjk.init.hems.hemsinterface.domain.bo.PatientInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.tr.DictDepart;
import com.hjk.init.hems.hemsinterface.domain.tr.DictExamItem;
import com.hjk.init.hems.hemsinterface.domain.tr.DictFeeItem;
import com.hjk.init.hems.hemsinterface.domain.tr.PatientDeptItemCheckUrl;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientDepart;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientExamItem;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientFeeItem;
import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpVocaPatient;
import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpVocaPatientConclusion;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpDictDepartMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpDictExamItemMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpDictFeeItemMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpPatientDeptItemCheckUrlMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpVocaPatientConclusionMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpVocaPatientDepartMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpVocaPatientExamItemMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpVocaPatientFeeItemMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpVocaPatientMapper;
import com.hjk.init.hems.hemsinterface.util.DateUtil8;
import com.hjk.init.hems.hemsinterface.util.KpMD5Util;
import com.hjk.init.hems.hemsinterface.util.Py;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RequiredArgsConstructor
@Service("shijitanKangpingReportWriter")
@Profile({"shijitan", "shijitan-dev"})
public class KangpingReportWriter {
    private final KpVocaPatientMapper patientMapper;
    private final KpDictDepartMapper departDictMapper;
    private final KpVocaPatientDepartMapper patientDepartMapper;
    private final KpPatientDeptItemCheckUrlMapper attachmentMapper;
    private final KpDictFeeItemMapper feeDictMapper;
    private final KpVocaPatientFeeItemMapper patientFeeMapper;
    private final KpDictExamItemMapper examDictMapper;
    private final KpVocaPatientExamItemMapper patientExamMapper;
    private final KpVocaPatientConclusionMapper conclusionMapper;

    @Transactional(transactionManager = "trTransactionManager", rollbackFor = Exception.class)
    public void save(PatientInfoRequest report) {
        save(report, 5);
    }

    @Transactional(transactionManager = "trTransactionManager", rollbackFor = Exception.class)
    public void save(PatientInfoRequest report, int patientState) {

        String reportMd5 = KpMD5Util.getMD5(JSON.toJSONString(report.getDeptInfos()));
        KpVocaPatient existingPatient = patientMapper.findKangpingPatientForSync(report.getPatientCode());
        if (!shouldImport(report.getPatientCode(), existingPatient, reportMd5)) {
            return;
        }
        log.info("开始处理体检人信息：{}", report.getPatientCode());
        int patientId = savePatient(report, patientState, reportMd5);
        
        for (DeptInfoRequest department : list(report.getDeptInfos())) {
            log.info("开始处理科室信息：{},{}", report.getPatientCode(), department.getDepartCode());
            saveDepartment(patientId, department);
        }
        Map<String, HealthGuidance> guidanceByDisease = new HashMap<>();
        for (HealthGuidance guidance : list(report.getHealthGuidance())) {
            if (guidance != null && StringUtils.hasText(guidance.getDiseaseName())) {
                guidanceByDisease.putIfAbsent(guidance.getDiseaseName(), guidance);
            }
        }
        for (ConclusionAndSuggest conclusion : list(report.getConclusionAndSuggest())) {
            saveConclusion(patientId, conclusion, guidanceByDisease.get(conclusion.getConclusionName()));
        }
    }

    private boolean shouldImport(String patientCode, KpVocaPatient existingPatient, String reportMd5) {
        if (existingPatient == null) {
            return true;
        }

        Integer state = existingPatient.getIsState();
        if (state != null && state >= 6) {
            return false;
        }
        if (!StringUtils.hasText(existingPatient.getThirdReportMd5())) {
            patientMapper.updateKangpingPatientThirdReportMd5(existingPatient.getIdPatient(), reportMd5);
            return false;
        }
        if (state != null && state == 5 && !reportMd5.equals(existingPatient.getThirdReportMd5())) {
            log.info("体检号{}，分科数据MD5变化，重置后重新导入", patientCode);
            resetPatientData(existingPatient.getIdPatient());
            return true;
        }
        if (state != null && state < 5) {
            log.info("体检号{}，状态已打回分科，重置后重新导入", patientCode);
            resetPatientData(existingPatient.getIdPatient());
            return true;
        }
        return false;
    }

    private void resetPatientData(int patientId) {
        attachmentMapper.deleteDepartmentAttachmentsForPatient(patientId);
        patientExamMapper.deleteKangpingPatientExams(patientId);
        patientMapper.deleteKangpingPatientExamItemSigns(patientId);
        patientFeeMapper.deleteKangpingPatientFees(patientId);
        conclusionMapper.deleteKangpingConclusions(patientId);
        patientDepartMapper.deleteKangpingPatientDeparts(patientId);
        patientMapper.deleteKangpingPatient(patientId);
    }

    private void saveDepartment(int patient, DeptInfoRequest item) {
        String code = externalCode(item.getDeptCode(), item.getDeptId());
        int depart = resolveDepart(item, code);
        int patientDepartId = savePatientDepart(patient, depart, item);
        replaceDepartmentAttachments(patientDepartId, list(item.getDeptItemCheckUrls()));
        for (FeeItemInfoRequest fee : list(item.getFeeItemInfos())) {
            saveFee(patient, depart, fee);
        }
    }

    private void replaceDepartmentAttachments(int patientDepartId, List<DeptItemCheckUrl> attachments) {
        List<PatientDeptItemCheckUrl> rows = new ArrayList<>(attachments.size());
        for (DeptItemCheckUrl attachment : attachments) {
            Assert.isTrue(attachment != null && StringUtils.hasText(attachment.getDeptCheckFileUrl()), "科室附件链接不能为空");
            PatientDeptItemCheckUrl row = new PatientDeptItemCheckUrl();
            row.setIdPatientDepart(patientDepartId);
            row.setDeptCheckFileUrl(attachment.getDeptCheckFileUrl());
            row.setDeptCheckFileType(blankToNull(attachment.getDeptCheckFileType()));
            row.setDeptCheckFileName(blankToNull(attachment.getDeptCheckFileName()));
            rows.add(row);
        }
        List<PatientDeptItemCheckUrl> existingRows = attachmentMapper.findDepartmentAttachments(patientDepartId);
        int updateCount = Math.min(existingRows.size(), rows.size());
        for (int index = 0; index < updateCount; index++) {
            PatientDeptItemCheckUrl row = rows.get(index);
            row.setIdPatientDeptItemCheckUrl(existingRows.get(index).getIdPatientDeptItemCheckUrl());
            attachmentMapper.updateDepartmentAttachment(row);
        }
        if (rows.size() > existingRows.size()) {
            attachmentMapper.insertDepartmentAttachments(rows.subList(existingRows.size(), rows.size()));
        }
    }

    private void saveFee(int patient, int depart, FeeItemInfoRequest item) {
        String code = externalCode(item.getFeeItemCode(), item.getFeeItemId());
        int fee = resolveFee(depart, item, code);
        int patientFee = savePatientFee(patient, depart, fee, item);
        for (ExamItemInfoRequest exam : list(item.getExamItemInfos())) {
            saveExam(patient, depart, patientFee, exam);
        }
    }

    private void saveExam(int patient, int depart, int patientFee, ExamItemInfoRequest item) {
        String code = externalCode(item.getExamItemId(), item.getRptItemCode());
        int exam = resolveExam(depart, item, code);
        savePatientExam(patient, depart, patientFee, exam, code, item);
    }

    /**
     * 这个方法已经默认是保存分科审核完的数据了
     * @param report
     * @return
     */
    private int savePatient(PatientInfoRequest report, int patientState, String reportMd5) {
        Integer id = patientMapper.findKangpingPatientId(report.getPatientCode());
        KpVocaPatient row = new KpVocaPatient();
        row.setPatientCode(report.getPatientCode());
        row.setPatientName(blankToNull(report.getPatientName()));
        row.setSex(blankToNull(report.getGender()));
        row.setAge(blankToNull(report.getAge()));
        row.setMarriage(blankToNull(report.getMarried()));
        row.setPhone(blankToNull(report.getPhone()));
        row.setIdentityCard(blankToNull(report.getIdCard()));
        row.setGroupName(blankToNull(report.getGroupName()));
        row.setRegisterName(blankToNull(report.getRegisterName()));
        row.setRegisterTime(blankToNull(report.getRegisterTime()));
        row.setOrgName(report.getOrgInfo() == null ? null : blankToNull(report.getOrgInfo().getOrgName()));
        row.setTaskName(report.getOrgTaskInfo() == null ? null : blankToNull(report.getOrgTaskInfo().getTaskName()));
        row.setStartExamTime(blankToNull(report.getFirstExamTime()));
        row.setDepartment(blankToNull(report.getUnitDepartName()));
        row.setUnitDepartName(row.getDepartment());
        row.setFirstExamCode(blankToNull(report.getFirstExamCode()));
        row.setFirstExamlTime(row.getStartExamTime());
        row.setFinalExamCode(blankToNull(report.getFinalExamCode()));
        row.setFianlExamTime(blankToNull(report.getFianlExamTime()));
        row.setPatientThirdCode(report.getPatientCode());
        row.setIsState(patientState);
        row.setThirdReportMd5(reportMd5);
        row.setFinalExamTime(StringUtils.hasText(report.getFinalExamTime()) ? report.getFinalExamTime() : row.getFianlExamTime());
        if (id == null) {
            log.info("{}需要新增", report.getPatientCode());
            patientMapper.insertKangpingPatient(row);
        } else {
            log.info("{}需要更新", report.getPatientCode());
            row.setIdPatient(id);
            patientMapper.updateKangpingPatient(row);
        }
        return row.getIdPatient();
    }

    private int resolveDepart(DeptInfoRequest item, String code) {
        Integer id = departDictMapper.findKangpingDepartId(code);
        if (id != null) {
            return id;
        }
        DictDepart row = new DictDepart();
        row.setThirdIdDepart(code);
        row.setDepartName(blankToNull(item.getDeptName()));
        row.setDepartType(blankToNull(item.getDepartType()));
        row.setBriefCode(blankToNull(Py.codeOf(row.getDepartName())));
        row.setOperateName("系统");
        row.setOperateTime(DateUtil8.getNowTime_EN());
        departDictMapper.insertKangpingDepart(row);
        return row.getIdDepart();
    }

    private int savePatientDepart(int patient, int depart, DeptInfoRequest item) {
        Integer id = patientDepartMapper.findKangpingPatientDepartId(patient, depart);
        VocaPatientDepart row = new VocaPatientDepart();
        row.setIdPatient(patient);
        row.setIdDepart(depart);
        row.setDepartName(blankToNull(item.getDeptName()));
        row.setThirdIdDepart(blankToNull(item.getDeptCode()));
        row.setIsState(blankToNull(item.getState()));
        row.setSummary(blankToNull(item.getSummary()));
        row.setSummaryTime(blankToNull(item.getSummaryTime()));
        row.setNote(blankToNull(item.getNote()));
        if (id == null) {
            patientDepartMapper.insertKangpingPatientDepart(row);
        } else {
            row.setIdPatientDepart(id);
            patientDepartMapper.updateKangpingPatientDepart(row);
        }
        return row.getIdPatientDepart();
    }

    private int resolveFee(int depart, FeeItemInfoRequest item, String code) {
        Integer id = feeDictMapper.findKangpingFeeId(depart, code);
        if (id != null) {
            return id;
        }
        DictFeeItem row = new DictFeeItem();
        row.setIdDepart(depart);
        row.setInterfaceCode1(code);
        row.setFeeItemName(blankToNull(item.getFeeItemName()));
        row.setBriefCode(blankToNull(Py.codeOf(row.getFeeItemName())));
        row.setOperateName("系统");
        row.setOperateTime(DateUtil8.getNowTime_EN());
        feeDictMapper.insertKangpingFee(row);
        return row.getIdFeeItem();
    }

    private int savePatientFee(int patient, int depart, int fee, FeeItemInfoRequest item) {
        Integer id = patientFeeMapper.findKangpingPatientFeeId(patient, depart, fee);
        VocaPatientFeeItem row = new VocaPatientFeeItem();
        row.setIdPatient(patient);
        row.setIdDepart(depart);
        row.setIdFeeItem(fee);
        row.setFeeItemName(blankToNull(item.getFeeItemName()));
        row.setNote(blankToNull(item.getDescribe()));
        row.setExamineTime(blankToNull(item.getCheckDate()));
        if (id == null) {
            patientFeeMapper.insertKangpingPatientFee(row);
        } else {
            row.setIdPatientFeeItem(id);
            patientFeeMapper.updateKangpingPatientFee(row);
        }
        return row.getIdPatientFeeItem();
    }

    private int resolveExam(int depart, ExamItemInfoRequest item, String code) {
        Integer id = examDictMapper.findKangpingExamId(depart, code);
        if (id != null) {
            return id;
        }
        DictExamItem row = new DictExamItem();
        row.setIdDepart(depart);
        row.setInterfaceCode1(code);
        row.setExamItemName(blankToNull(item.getExamItemName()));
        row.setBriefCode(blankToNull(Py.codeOf(row.getExamItemName())));
        row.setValuetype(NumberUtil.isNumber(item.getExamItemValue()) ? "2" : "1");
        row.setOperateName("系统");
        row.setOperateTime(DateUtil8.getNowTime_EN());
        examDictMapper.insertKangpingExam(row);
        return row.getIdExamItem();
    }

    private void savePatientExam(int patient, int depart, int patientFee, int exam, String code, ExamItemInfoRequest item) {
        Integer id = patientExamMapper.findKangpingPatientExamId(patientFee, code, exam);
        VocaPatientExamItem row = new VocaPatientExamItem();
        row.setIdPatient(patient);
        row.setIdDepart(depart);
        row.setIdPatientFeeItem(patientFee);
        row.setIdExamItem(exam);
        row.setExamItemName(blankToNull(item.getExamItemName()));
        row.setThirdItemCode(code);
        row.setExamItemValue(blankToNull(item.getExamItemValue()));
        row.setRangeValue(blankToNull(item.getRangeValue()));
        row.setUnit(blankToNull(item.getUnit()));
        row.setLisTag(blankToNull(item.getExamItemLisTag()));
        row.setNote(blankToNull(item.getExamItemNote()));
        row.setConclusion(blankToNull(item.getExamItemSummary()));
        row.setDiagnosticResult(blankToNull(item.getExamItemView()));
        row.setOperateName(blankToNull(item.getExamItemOperateName()));
        row.setOperateTime(blankToNull(item.getExamItemOperateTime()));
        row.setCheckDoctorName(blankToNull(item.getCheckDoctorName()));
        row.setReviewDoctorName(blankToNull(item.getReviewDoctorName()));
        row.setCheckDate(blankToNull(item.getCheckDate()));
        if (id == null) {
            patientExamMapper.insertKangpingPatientExam(row);
        } else {
            row.setIdPatientExamItem(id);
            patientExamMapper.updateKangpingPatientExam(row);
        }
    }

    private void saveConclusion(int patient, ConclusionAndSuggest item, HealthGuidance guidance) {
        KpVocaPatientConclusion row = new KpVocaPatientConclusion();
        row.setIdPatient(patient);
        row.setConclusionName(blankToNull(item.getConclusionName()));
        row.setSuggest(blankToNull(item.getSuggest()));
        row.setDisplayOrder(item.getConclusionOrder());
        row.setHealthProblemType(StringUtils.hasText(item.getType()) ? item.getType() : "2");
        row.setAnalysis(guidance == null ? null : blankToNull(guidance.getGuidance()));
        Integer id = conclusionMapper.findKangpingConclusionId(patient, row.getConclusionName(), row.getSuggest());
        if (id == null) {
            conclusionMapper.insertKangpingConclusion(row);
        } else {
            row.setIdPatientConclusion(id);
            conclusionMapper.updateKangpingConclusion(row);
        }
    }

    private static String blankToNull(String value) {
        return StringUtils.hasText(value) ? value : null;
    }

    private static String externalCode(String code, String fallback) {
        String selected = StringUtils.hasText(code) ? code : fallback;
        Assert.hasText(selected, "缺少体软字典编码");
        return selected;
    }

    private static <T> List<T> list(List<T> values) {
        return values == null ? Collections.emptyList() : values;
    }
}
