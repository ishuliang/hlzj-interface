package com.hjk.init.hems.hemsinterface.service.shijitan.kangping;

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
        Assert.hasText(report.getPatientCode(), "体检号不能为空");
        Assert.hasText(report.getPatientName(), "姓名不能为空");
        log.info("开始处理体检人信息：{}", report.getPatientCode());
        int patientId = savePatient(report);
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
        attachmentMapper.deleteDepartmentAttachments(patientDepartId);
        if (attachments.isEmpty()) {
            return;
        }
        List<PatientDeptItemCheckUrl> rows = new ArrayList<>(attachments.size());
        for (DeptItemCheckUrl attachment : attachments) {
            PatientDeptItemCheckUrl row = new PatientDeptItemCheckUrl();
            row.setIdPatientDepart(patientDepartId);
            if (attachment != null) {
                row.setDeptCheckFileUrl(attachment.getDeptCheckFileUrl());
                row.setDeptCheckFileType(attachment.getDeptCheckFileType());
                row.setDeptCheckFileName(attachment.getDeptCheckFileName());
            }
            rows.add(row);
        }
        attachmentMapper.insertDepartmentAttachments(rows);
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

    private int savePatient(PatientInfoRequest report) {
        Integer id = patientMapper.findKangpingPatientId(report.getPatientCode());
        KpVocaPatient row = new KpVocaPatient();
        row.setPatientCode(report.getPatientCode());
        row.setPatientName(report.getPatientName());
        row.setSex(report.getGender());
        row.setAge(report.getAge());
        row.setMarriage(report.getMarried());
        row.setPhone(report.getPhone());
        row.setIdentityCard(report.getIdCard());
        row.setGroupName(report.getGroupName());
        row.setRegisterName(report.getRegisterName());
        row.setRegisterTime(report.getRegisterTime());
        row.setOrgName(report.getOrgInfo() == null ? null : report.getOrgInfo().getOrgName());
        row.setTaskName(report.getOrgTaskInfo() == null ? null : report.getOrgTaskInfo().getTaskName());
        row.setStartExamTime(report.getFirstExamTime());
        row.setDepartment(report.getUnitDepartName());
        row.setUnitDepartName(report.getUnitDepartName());
        row.setFirstExamCode(report.getFirstExamCode());
        row.setFirstExamlTime(report.getFirstExamTime());
        row.setFinalExamCode(report.getFinalExamCode());
        row.setFianlExamTime(report.getFianlExamTime());
        row.setPatientThirdCode(report.getPatientCode());
        row.setFinalExamTime(report.getFinalExamTime() == null ? report.getFianlExamTime() : report.getFinalExamTime());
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
        row.setDepartName(item.getDeptName());
        row.setDepartType(item.getDepartType());
        row.setBriefCode(Py.codeOf(item.getDeptName()));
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
        row.setDepartName(item.getDeptName());
        row.setThirdIdDepart(item.getDeptCode());
        row.setIsState(item.getState());
        row.setSummary(item.getSummary());
        row.setSummaryTime(item.getSummaryTime());
        row.setNote(item.getNote());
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
        row.setFeeItemName(item.getFeeItemName());
        row.setBriefCode(Py.codeOf(item.getFeeItemName()));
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
        row.setFeeItemName(item.getFeeItemName());
        row.setNote(item.getDescribe());
        row.setExamineTime(item.getCheckDate());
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
        row.setExamItemName(item.getExamItemName());
        row.setBriefCode(Py.codeOf(item.getExamItemName()));
        row.setValuetype(NumberUtil.isNumber(item.getExamItemValue()) ? "2" : "1");
        row.setOperateName("系统");
        row.setOperateTime(DateUtil8.getNowTime_EN());
        examDictMapper.insertKangpingExam(row);
        return row.getIdExamItem();
    }

    private void savePatientExam(int patient, int depart, int patientFee, int exam, String code, ExamItemInfoRequest item) {
        Integer id = patientExamMapper.findKangpingPatientExamId(patientFee, code);
        VocaPatientExamItem row = new VocaPatientExamItem();
        row.setIdPatient(patient);
        row.setIdDepart(depart);
        row.setIdPatientFeeItem(patientFee);
        row.setIdExamItem(exam);
        row.setExamItemName(item.getExamItemName());
        row.setThirdItemCode(item.getExamItemId());
        row.setExamItemValue(item.getExamItemValue());
        row.setRangeValue(item.getRangeValue());
        row.setUnit(item.getUnit());
        row.setLisTag(item.getExamItemLisTag());
        row.setNote(item.getExamItemNote());
        row.setConclusion(item.getExamItemSummary());
        row.setDiagnosticResult(item.getExamItemView());
        row.setOperateName(item.getExamItemOperateName());
        row.setOperateTime(item.getExamItemOperateTime());
        row.setCheckDoctorName(item.getCheckDoctorName());
        row.setReviewDoctorName(item.getReviewDoctorName());
        row.setCheckDate(item.getCheckDate());
        if (id == null) {
            patientExamMapper.insertKangpingPatientExam(row);
        } else {
            row.setIdPatientExamItem(id);
            patientExamMapper.updateKangpingPatientExam(row);
        }
    }

    private void saveConclusion(int patient, ConclusionAndSuggest item, HealthGuidance guidance) {
        Integer id = conclusionMapper.findKangpingConclusionId(patient, item.getConclusionName(), item.getSuggest());
        KpVocaPatientConclusion row = new KpVocaPatientConclusion();
        row.setIdPatient(patient);
        row.setConclusionName(item.getConclusionName());
        row.setSuggest(item.getSuggest());
        row.setDisplayOrder(item.getConclusionOrder());
        row.setHealthProblemType(item.getType());
        row.setAnalysis(guidance == null ? null : guidance.getGuidance());
        if (id == null) {
            conclusionMapper.insertKangpingConclusion(row);
        } else {
            row.setIdPatientConclusion(id);
            conclusionMapper.updateKangpingConclusion(row);
        }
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
