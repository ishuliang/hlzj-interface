package com.hjk.init.hems.hemsinterface.service.shijitan.kangping;

import com.hjk.init.hems.hemsinterface.config.KpWeiningApiProperties;
import com.hjk.init.hems.hemsinterface.domain.bo.KpDeptInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.KpExamItemCheckUrl;
import com.hjk.init.hems.hemsinterface.domain.bo.KpExamItemInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.KpExaminationFormDepartImportBO;
import com.hjk.init.hems.hemsinterface.domain.bo.KpExaminationFormFeeItemImportBO;
import com.hjk.init.hems.hemsinterface.domain.bo.KpExaminationFormImportBO;
import com.hjk.init.hems.hemsinterface.domain.bo.KpExaminationFormItemImportBO;
import com.hjk.init.hems.hemsinterface.domain.bo.KpFeeItemInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.KpPatientInfoDataResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.KpPatientInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.KpThirdApiResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.QueryPatientCodeRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.weining.KpPatientExamResultRequestParam;
import com.hjk.init.hems.hemsinterface.domain.bo.weining.KpThirdConstant;
import com.hjk.init.hems.hemsinterface.domain.dto.KpOperate;
import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpDictFeeExam;
import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpGeneralDictUser;
import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpGeneralDictDepart;
import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpGeneralDictExamItem;
import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpGeneralDictFeeItem;
import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpGeneralVocaPatient;
import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpGeneralVocaPatientDepart;
import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpGeneralVocaPatientExamItem;
import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpGeneralVocaPatientFeeItem;
import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpSysCodeType;
import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpVocaPatientExamItemPicture;
import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpVocaPatientExamItemPictureConvert;
import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpVocaPatientExamItemSign;
import com.hjk.init.hems.hemsinterface.exceptions.MyBusinessException;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpDictFeeExamMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpGeneralDictDepartMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpGeneralDictExamItemMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpGeneralDictFeeItemMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpGeneralVocaPatientDepartMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpGeneralVocaPatientExamItemMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpGeneralVocaPatientFeeItemMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpGeneralVocaPatientMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpSysCodeTypeMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpVocaPatientExamItemPictureConvertMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpVocaPatientExamItemPictureMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpVocaPatientExamItemSignMapper;
import com.hjk.init.hems.hemsinterface.util.DateUtil8;
import com.hjk.init.hems.hemsinterface.util.KpHttpRequestUtil;
import com.hjk.init.hems.hemsinterface.util.KpMD5Util;
import com.hjk.init.hems.hemsinterface.util.KpRedisUtil;
import com.hjk.init.hems.hemsinterface.util.Py;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.ListUtil;
import cn.hutool.core.date.DateField;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.exceptions.ExceptionUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdcardUtil;
import jcifs.CIFSContext;
import jcifs.context.SingletonContext;
import jcifs.smb.NtlmPasswordAuthenticator;
import jcifs.smb.SmbFile;
import jcifs.smb.SmbFileInputStream;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.TypeReference;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import lombok.extern.slf4j.Slf4j;
import org.apache.logging.log4j.util.Strings;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tk.mybatis.mapper.entity.Example;
import javax.annotation.Resource;
import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Profile;

@Slf4j
@Service
@Profile({"shijitan", "shijitan-dev"})
public class KpGeneralExamDataService {
    @Resource
    private KpGeneralVocaPatientMapper vocapatientMapper;

    @Resource(name = "kpGeneralThreadPoolTaskExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;

    @Resource
    private KpGeneralDictExamItemMapper dictExamItemMapper;

    @Resource
    private KpGeneralVocaPatientDepartMapper vocaPatientDepartMapper;

    @Resource
    private KpGeneralVocaPatientExamItemMapper vocaPatientExamItemMapper;

    @Resource
    private KpGeneralVocaPatientFeeItemMapper vocaPatientFeeItemMapper;

    @Resource
    private KpGeneralDictDepartMapper dictdepartMapper;

    @Resource
    private KpGeneralDictFeeItemMapper dictFeeItemMapper;

    @Resource
    private KpDictFeeExamMapper dictFeeExamMapper;

    @Resource
    private KpVocaPatientExamItemPictureMapper vocaPatientExamItemPictureMapper;

    @Resource
    private KpVocaPatientExamItemSignMapper vocaPatientExamItemSignMapper;

    @Resource
    private KpVocaPatientExamItemPictureConvertMapper vocaPatientExamItemPictureConvertMapper;

    @Resource
    private KpRedisUtil redisUtil;

    @Resource
    private KpSysCodeTypeMapper sysCodeTypeMapper;

    @Resource
    private KpHttpRequestUtil httpRequestUtil;

    @Resource
    private KpWeiningApiProperties weiningApiProperties;

    @Resource
    private KpSysConfigService sysConfigService;

    Integer operateId = -2;

    @Value("${hospital.operateName:主检系统}")
    String operateName;

    @Value("${spring.hospital:helian}")
    String springHospital;

    private static final String localDir = "/data/helianHome/staticfiles";

    private static final Map<String, String> SMB_URL_CACHE = new ConcurrentHashMap<>();

    private static final Object PEOPLE_TYPE_LOCK = new Object();

    private static final String REPORT_IMPORT_LOCK_KEY_PREFIX = "weining:report:import:";

    private static final int REPORT_IMPORT_LOCK_EXPIRE_SECONDS = 600;

    private static final String WEINING_FORCE_END_NOTE_MARKER = "[WEINING_FORCE_END]";

    private <E extends Exception> boolean executeWithReportImportLock(String patientCode, String operation,
                                                                       boolean throwWhenOccupied,
                                                                       ReportImportAction<E> action) throws E {
        String lockKey = buildReportImportLockKey(patientCode);
        String lockValue = UUID.randomUUID().toString();
        boolean lockAcquired = false;
        try {
            lockAcquired = redisUtil.getLock(lockKey, lockValue, REPORT_IMPORT_LOCK_EXPIRE_SECONDS);
            if (!lockAcquired) {
                log.warn("卫宁报告正在{}中，patientCode:{}", operation, patientCode);
                if (throwWhenOccupied) {
                    throw new MyBusinessException(-1, "该体检单正在处理中，请稍后再试");
                }
                return false;
            }
            action.execute();
            return true;
        } finally {
            if (lockAcquired) {
                boolean released = redisUtil.releaseLock(lockKey, lockValue);
                log.info("释放卫宁报告{}锁结果:{}, patientCode:{}", operation, released, patientCode);
            }
        }
    }

    private String buildReportImportLockKey(String patientCode) {
        return REPORT_IMPORT_LOCK_KEY_PREFIX + normalizePatientCodeForLock(patientCode);
    }

    private String normalizePatientCodeForLock(String patientCode) {
        return StrUtil.trim(patientCode).toUpperCase(Locale.ROOT);
    }

    private boolean isRerunningOrQueued(KpGeneralVocaPatient vocaPatient) {
        return vocaPatient != null
                && (Objects.equals(vocaPatient.getCanPushReport(), 1)
                || Objects.equals(vocaPatient.getIsRunning(), 1));
    }

    private void applySpecialDeptSummary(KpExaminationFormDepartImportBO departImportBO) {
        if (departImportBO == null) {
            return;
        }
        String deptName = departImportBO.getDepartmentName();
        String specialDeptValues = sysConfigService.getConfigValue("SpecialDeptSummary");
        log.info("【小结特殊处理】科室名={}，SpecialDeptSummary配置={}，原始科室summary={}",
                deptName, specialDeptValues, departImportBO.getDepartmentSummary());
        if (StrUtil.isBlank(specialDeptValues) || StrUtil.isBlank(deptName)) {
            return;
        }
        List<String> valueList = StrUtil.split(specialDeptValues, ",");
        // 配置项可能带空格，匹配时 trim
        boolean matched = valueList.stream()
                .filter(StrUtil::isNotBlank)
                .map(String::trim)
                .anyMatch(deptName::equals);
        if (!matched) {
            return;
        }

        List<KpExaminationFormFeeItemImportBO> feeItemList = departImportBO.getExaminationFormFeeItemImportBOList();
        if (CollUtil.isEmpty(feeItemList)) {
            log.info("【小结特殊处理】科室={} 收费项列表为空，跳过", deptName);
            return;
        }

        // 1. 按收费项各自补全空 summary
        for (KpExaminationFormFeeItemImportBO feeItem : feeItemList) {
            if (feeItem == null) {
                continue;
            }
            if (StrUtil.isNotBlank(feeItem.getSummary())) {
                continue;
            }
            String feeSummary = buildFeeItemSummary(feeItem);
            if (StrUtil.isNotBlank(feeSummary)) {
                feeItem.setSummary(feeSummary);
                log.info("【小结特殊处理】收费项={} 空小结已补全，长度={}", feeItem.getFeeItemName(), feeSummary.length());
            } else {
                log.info("【小结特殊处理】收费项={} 检查项无法拼出小结", feeItem.getFeeItemName());
            }
        }

        // 2. 科室小结为空时，用各收费项 summary 汇总去重
        if (StrUtil.isBlank(departImportBO.getDepartmentSummary())) {
            Set<String> deptValues = new LinkedHashSet<>();
            for (KpExaminationFormFeeItemImportBO feeItem : feeItemList) {
                if (feeItem == null || StrUtil.isBlank(feeItem.getSummary())) {
                    continue;
                }
                deptValues.add(feeItem.getSummary().trim());
            }
            if (CollUtil.isNotEmpty(deptValues)) {
                String deptSummary = String.join("\n", deptValues);
                departImportBO.setDepartmentSummary(deptSummary);
                log.info("【小结特殊处理】科室={} 空小结已补全，收费项段数={}，长度={}",
                        deptName, deptValues.size(), deptSummary.length());
            } else {
                log.info("【小结特殊处理】科室={} 无法从收费项拼出科室小结", deptName);
            }
        } else {
            log.info("【小结特殊处理】科室={} 原小结非空，不覆盖", deptName);
        }
    }

    private String buildFeeItemSummary(KpExaminationFormFeeItemImportBO feeItem) {
        if (feeItem == null || CollUtil.isEmpty(feeItem.getExaminationItemList())) {
            return "";
        }
        Set<String> values = new LinkedHashSet<>();
        for (KpExaminationFormItemImportBO examItem : feeItem.getExaminationItemList()) {
            if (examItem == null) {
                continue;
            }
            String summaryValue = resolveExamItemSummaryValue(examItem);
            log.info("【buildFeeItemSummary】收费项={}，检查项={}，examItemValue={}，itemCheckResult={}，rangeValue={}，最终值={}",
                    feeItem.getFeeItemName(),
                    examItem.getItemName(),
                    StrUtil.sub(examItem.getExamItemValue(), 0, 30),
                    StrUtil.sub(examItem.getItemCheckResult(), 0, 30),
                    StrUtil.sub(examItem.getRangeValue(), 0, 30),
                    StrUtil.sub(summaryValue, 0, 50));
            if (StrUtil.isBlank(summaryValue)) {
                continue;
            }
            values.add(summaryValue.trim());
        }
        return String.join("\n", values);
    }

    private String resolveExamItemSummaryValue(KpExaminationFormItemImportBO examItem) {
        if (examItem == null) {
            return "";
        }
        if (StrUtil.isNotBlank(examItem.getItemCheckResult())) {
            return examItem.getItemCheckResult();
        }
        if (StrUtil.isNotBlank(examItem.getRangeValue())) {
            return examItem.getRangeValue();
        }
        return StrUtil.blankToDefault(examItem.getExamItemValue(), "");
    }

    @Transactional(rollbackFor = Exception.class)
    public void saveFeeItem(Integer idPatient, Integer departId, List<KpExaminationFormFeeItemImportBO> examinationFormFeeItemImportBOList, KpExaminationFormDepartImportBO examinationFormDepartImportBO) {

        Set<KpGeneralDictFeeItem> passDictFeeItem = new HashSet<>();

        if (CollUtil.isEmpty(examinationFormFeeItemImportBOList)) {
            return;
        }
        // 查询所有收费项
        for (KpExaminationFormFeeItemImportBO examinationFormFeeItemImportBO : examinationFormFeeItemImportBOList) {

            List<KpExaminationFormItemImportBO> examinationItemList = examinationFormFeeItemImportBO.getExaminationItemList();

            KpGeneralDictFeeItem dictFeeItem = null;
            // 查询字典收费项
            Example example = new Example(KpGeneralDictFeeItem.class);
            example.createCriteria().andEqualTo("idDepart",departId)
                    .andEqualTo("feeItemName", examinationFormFeeItemImportBO.getFeeItemName());
            KpGeneralDictFeeItem dictFeeItemOld = dictFeeItemMapper.selectOneByExample(example);
            if (dictFeeItemOld != null) {
                passDictFeeItem.add(dictFeeItemOld);
                dictFeeItem = dictFeeItemOld;
            } else {
                // 新增字典收费项
                dictFeeItem = new KpGeneralDictFeeItem();
                dictFeeItem.setIsState(examinationFormFeeItemImportBO.getIsState());
                dictFeeItem.setFeeItemName(examinationFormFeeItemImportBO.getFeeItemName());
                dictFeeItem.setBriefCode(briefCodeOf(examinationFormFeeItemImportBO.getFeeItemName()));
                dictFeeItem.setIdOperate(operateId);
                dictFeeItem.setOperateName(operateName);
                dictFeeItem.setIdDepart(departId);
                dictFeeItem.setOperateTime(DateUtil8.getNowTime_EN());
                dictFeeItem.setPrice(new BigDecimal(1.0));
                dictFeeItem.setLimitDiscount("0");
                dictFeeItem.setIsConsum("0");
                dictFeeItem.setDisplayOrder(examinationFormFeeItemImportBO.getDisplayOrder());
                dictFeeItem.setInterfaceCode1(examinationFormFeeItemImportBO.getFeeItemCode());
                // dictFeeItem.setDataType(2);
                int i = dictFeeItemMapper.insertSelective(dictFeeItem);
                log.info("字典收费项:{},新增结果：{}",examinationFormFeeItemImportBO.getFeeItemName(), i);
                // 查询字典收费项
                Example example1 = new Example(KpGeneralDictFeeItem.class);
                example1.createCriteria().andEqualTo("idDepart",departId)
                        .andEqualTo("feeItemName", examinationFormFeeItemImportBO.getFeeItemName());
                KpGeneralDictFeeItem dictFeeItemNew = dictFeeItemMapper.selectOneByExample(example1);
                passDictFeeItem.add(dictFeeItemNew);
                dictFeeItem = dictFeeItemNew;
            }
            Example example1 = buildVocaPatientFeeItemExample(idPatient, dictFeeItem, examinationFormFeeItemImportBO);
            List<KpGeneralVocaPatientFeeItem> vocaPatientFeeItemList = vocaPatientFeeItemMapper.selectByExample(example1);
            if (vocaPatientFeeItemList.size() > 0) {
                updateExistingFeeItemForWeiningStatus(idPatient, examinationFormFeeItemImportBO, vocaPatientFeeItemList.get(0));
                continue;
            }
            if (shouldApplyRenjiWeiningFeeItemStatus(examinationFormFeeItemImportBO)) {
                log.info("卫宁仁济收费项未匹配到本地收费项，按新收费项录入，idPatient={}，feeItemCode={}，feeItemName={}",
                        idPatient, examinationFormFeeItemImportBO.getFeeItemCode(), examinationFormFeeItemImportBO.getFeeItemName());
            }
            KpGeneralVocaPatientFeeItem vocaPatientFeeItem = new KpGeneralVocaPatientFeeItem();
            vocaPatientFeeItem.setIdPatient(idPatient);
            vocaPatientFeeItem.setIdFeeItem(dictFeeItem.getIdFeeItem());
            vocaPatientFeeItem.setFeeItemName(dictFeeItem.getFeeItemName());
            vocaPatientFeeItem.setPrice(dictFeeItem.getPrice());
            vocaPatientFeeItem.setFactprice(dictFeeItem.getPrice());
            vocaPatientFeeItem.setIsSuitType("3");
            vocaPatientFeeItem.setIsFeeType("0");
            vocaPatientFeeItem.setIsDataFrom("0");
            vocaPatientFeeItem.setIsRegister("1");
            vocaPatientFeeItem.setIsFeeState("1");
            vocaPatientFeeItem.setOperateTime(DateUtil8.getNowTime_EN());
            vocaPatientFeeItem.setExamineName(examinationFormFeeItemImportBO.getCheckDoctorName());
            vocaPatientFeeItem.setExamineTime(examinationFormFeeItemImportBO.getCheckDate());
            vocaPatientFeeItem.setCheckDoctorNamePic(examinationFormFeeItemImportBO.getCheckDoctorNamePic());
            vocaPatientFeeItem.setReviewDoctorName(examinationFormFeeItemImportBO.getReviewDoctorName());
            vocaPatientFeeItem.setReviewDoctorNamePic(examinationFormFeeItemImportBO.getReviewDoctorNamePic());
            if ("2".equals(examinationFormFeeItemImportBO.getIsCheck())) {
                vocaPatientFeeItem.setIsExamine("3");
            } else {
                vocaPatientFeeItem.setIsExamine("1");
            }
            applyRenjiWeiningFeeItemStatus(vocaPatientFeeItem, examinationFormFeeItemImportBO);
            vocaPatientFeeItem.setIsConsum("0");
            if (CollUtil.isNotEmpty(examinationItemList)) {
                vocaPatientFeeItem.setExamineName(examinationItemList.get(0).getExamItemOperateName());
                vocaPatientFeeItem.setExamineTime(examinationItemList.get(0).getExamItemOperateTime());
            }
            vocaPatientFeeItem.setIdDepart(dictFeeItem.getIdDepart());
            vocaPatientFeeItem.setThirdFeeCode(examinationFormFeeItemImportBO.getFeeItemCode());
            vocaPatientFeeItem.setSummary(examinationFormFeeItemImportBO.getSummary());
            int i = vocaPatientFeeItemMapper.insertSelective(vocaPatientFeeItem);
            if (i != 1) {
                log.error("收费项信息录入失败: {}", vocaPatientFeeItem.getFeeItemName());
                return;
            }
            // 检查项录入
            saveExamItem(idPatient,dictFeeItem, examinationFormFeeItemImportBO.getExaminationItemList(), examinationFormDepartImportBO);
        }
    }

    private Example buildVocaPatientFeeItemExample(Integer idPatient, KpGeneralDictFeeItem dictFeeItem,
                                                   KpExaminationFormFeeItemImportBO feeItemImportBO) {
        Example example = new Example(KpGeneralVocaPatientFeeItem.class);
        Example.Criteria criteria = example.createCriteria().andEqualTo("idPatient", idPatient);
        if (shouldApplyRenjiWeiningFeeItemStatus(feeItemImportBO)) {
            criteria.andEqualTo("thirdFeeCode", StrUtil.trim(feeItemImportBO.getFeeItemCode()));
        } else {
            criteria.andEqualTo("idFeeItem", dictFeeItem.getIdFeeItem());
        }
        return example;
    }

    private void updateExistingFeeItemForWeiningStatus(Integer idPatient,
                                                       KpExaminationFormFeeItemImportBO feeItemImportBO,
                                                       KpGeneralVocaPatientFeeItem existingFeeItem) {
        if (!shouldApplyRenjiWeiningFeeItemStatus(feeItemImportBO)) {
            return;
        }
        if (existingFeeItem == null || existingFeeItem.getIdPatientFeeItem() == null) {
            log.warn("卫宁仁济收费项状态匹配结果无主键，跳过状态同步，idPatient={}，feeItemCode={}，feeItemName={}",
                    idPatient, feeItemImportBO.getFeeItemCode(), feeItemImportBO.getFeeItemName());
            return;
        }
        KpGeneralVocaPatientFeeItem update = new KpGeneralVocaPatientFeeItem();
        update.setIdPatientFeeItem(existingFeeItem.getIdPatientFeeItem());
        update.setIsExamine(existingFeeItem.getIsExamine());
        update.setNote(existingFeeItem.getNote());
        update.setThirdFeeCode(StrUtil.trim(feeItemImportBO.getFeeItemCode()));
        applyRenjiWeiningFeeItemStatus(update, feeItemImportBO);
        int updated = vocaPatientFeeItemMapper.updateByPrimaryKeySelective(update);
        if (updated != 1) {
            log.warn("卫宁仁济收费项状态更新失败，跳过继续同步，idPatient={}，idPatientFeeItem={}，feeItemCode={}，feeItemName={}，updated={}",
                    idPatient, existingFeeItem.getIdPatientFeeItem(), feeItemImportBO.getFeeItemCode(), feeItemImportBO.getFeeItemName(), updated);
        }
    }

    private boolean shouldApplyRenjiWeiningFeeItemStatus(KpExaminationFormFeeItemImportBO feeItemImportBO) {
        if (feeItemImportBO == null || StrUtil.isBlank(feeItemImportBO.getFeeItemCode())) {
            return false;
        }
        if (feeItemImportBO.getDeclined() == null && feeItemImportBO.getForceEnd() == null) {
            return false;
        }
        return "renji".equalsIgnoreCase(springHospital)
                || "shanghairenji".equalsIgnoreCase(springHospital)
                || StrUtil.containsIgnoreCase(operateName, "仁济");
    }

    private void applyRenjiWeiningFeeItemStatus(KpGeneralVocaPatientFeeItem feeItem,
                                                KpExaminationFormFeeItemImportBO feeItemImportBO) {
        if (!shouldApplyRenjiWeiningFeeItemStatus(feeItemImportBO) || feeItem == null) {
            return;
        }
        if (feeItemImportBO.getDeclined() != null) {
            feeItem.setIsExamine(Boolean.TRUE.equals(feeItemImportBO.getDeclined()) ? "3" : "1");
        }
        if (feeItemImportBO.getForceEnd() != null) {
            feeItem.setNote(applyForceEndNoteMarker(feeItem.getNote(), Boolean.TRUE.equals(feeItemImportBO.getForceEnd())));
        }
    }

    private String applyForceEndNoteMarker(String note, boolean forceEnd) {
        String cleanedNote = removeForceEndNoteMarker(note);
        if (!forceEnd) {
            return cleanedNote;
        }
        if (StrUtil.isBlank(cleanedNote)) {
            return WEINING_FORCE_END_NOTE_MARKER;
        }
        return cleanedNote + ";" + WEINING_FORCE_END_NOTE_MARKER;
    }

    private String removeForceEndNoteMarker(String note) {
        if (StrUtil.isBlank(note)) {
            return note;
        }
        String cleaned = note.replace(WEINING_FORCE_END_NOTE_MARKER, "")
                .replaceAll(";{2,}", ";")
                .replaceAll("^;|;$", "");
        return StrUtil.isBlank(cleaned) ? "" : cleaned;
    }

    @Transactional(rollbackFor = Exception.class)
    public void saveExamItem(Integer idPatient, KpGeneralDictFeeItem dictFeeItem, List<KpExaminationFormItemImportBO> examinationItemList, KpExaminationFormDepartImportBO examinationFormDepartImportBO) {

        if (CollUtil.isEmpty(examinationItemList)) {
            return;
        }

        //如果有血压检查项，做特殊处理成 两个检查项 收缩压和舒张压
//        examinationItemList = bloodPressureCheckItemHandle(examinationItemList);

        for (KpExaminationFormItemImportBO examinationItem : examinationItemList) {
            // 保存检查项
            List<KpGeneralDictExamItem> dictExamItemList = dictExamItemMapper.selectByDeptAndFeeAndExam(
                    dictFeeItem.getIdDepart(), dictFeeItem.getIdFeeItem(), examinationItem.getItemName());
            if (dictExamItemList.size() == 0) {
                log.error("检查项信息不存在: {}，尝试插入字典检查信息", examinationItem.getItemName());
                KpGeneralDictExamItem dictExamItem = new KpGeneralDictExamItem();
                dictExamItem.setExamItemName(examinationItem.getItemName());
                dictExamItem.setBriefCode(briefCodeOf(examinationItem.getItemName()));
                dictExamItem.setIsState("1");
                dictExamItem.setIdOperate(operateId);
                dictExamItem.setOperateName(operateName);
                dictExamItem.setOperateTime(DateUtil8.getNowTime_EN());
                dictExamItem.setIdDepart(dictFeeItem.getIdDepart());
                dictExamItem.setInterfaceCode1(examinationItem.getItemCode());
                // 检查项类型判断 这里如果检查项的值为纯数字那么设置为计算型检查项，否则设置为录入型检查项
                // 1为录入型 2为计算型结果 3 为体征型结果
                if (NumberUtil.isNumber(examinationItem.getExamItemValue())) {
                    dictExamItem.setValuetype("2");
                } else {
                    dictExamItem.setValuetype("1");
                }
                dictExamItem.setDisplayOrder(examinationItem.getDisplayOrder());
                // main分支字段被删除
                // dictExamItem.setDataType(2);
                if ("LIS".equalsIgnoreCase(examinationFormDepartImportBO.getDepartmentType())) {
                    String lisBasisTemplate = sysConfigService.getConfigValue("lisBasisTemplate");
                    if (Strings.isBlank(lisBasisTemplate)) {
                        dictExamItem.setBasisTemplate("${itemName}：${itemValue}${unit}");
                    } else {
                        dictExamItem.setBasisTemplate(lisBasisTemplate);
                    }
                } else {
                    String pacsBasisTemplate = sysConfigService.getConfigValue("pacsBasisTemplate");
                    if (Strings.isBlank(pacsBasisTemplate)) {
                        dictExamItem.setBasisTemplate("${sourceSummary}");
                    } else {
                        dictExamItem.setBasisTemplate(pacsBasisTemplate);
                    }
                }
                // dictExamItem.setInterfaceCode1(examinationItem.getRptItemCode());
                int i = dictExamItemMapper.insertSelective(dictExamItem);
                log.info("字典检查项:{},新增结果：{}",examinationItem.getItemName(), i);
                if (i != 1 || dictExamItem.getIdExamItem() == null) {
                    throw new MyBusinessException(-1, "检查项字典新增失败或未返回主键：" + dictExamItem.getExamItemName());
                }
                // 使用本次插入返回的主键，避免同科室同名旧项抢占收费映射。
                dictExamItemList = Collections.singletonList(dictExamItem);

                // 插入检查项、收费项关联表
                KpDictFeeExam dictFeeExam = new KpDictFeeExam();
                dictFeeExam.setIdFeeItem(dictFeeItem.getIdFeeItem());
                dictFeeExam.setIdExamItem(dictExamItemList.get(0).getIdExamItem());
                dictFeeExam.setOperateTime(DateUtil8.getNowTime_EN());
                dictFeeExam.setIdOperate(operateId);
                dictFeeExam.setOperateName(operateName);

                Example example2 = new Example(KpDictFeeExam.class);
                example2.createCriteria().andEqualTo("idFeeItem", dictFeeItem.getIdFeeItem())
                        .andEqualTo("idExamItem", dictExamItemList.get(0).getIdExamItem());
                KpDictFeeExam dictFeeExam1 = dictFeeExamMapper.selectOneByExample(example2);
                if (dictFeeExam1 == null) {
                    int i1 = dictFeeExamMapper.insertSelective(dictFeeExam);
                    if (i1 != 1) {
                        log.error("检查项、收费项关联信息录入失败: {}", examinationItem.getItemName());
                    }
                }
            } else {
                // 插入检查项、收费项关联表
                KpDictFeeExam dictFeeExam = new KpDictFeeExam();
                dictFeeExam.setIdFeeItem(dictFeeItem.getIdFeeItem());
                dictFeeExam.setIdExamItem(dictExamItemList.get(0).getIdExamItem());
                dictFeeExam.setOperateTime(DateUtil8.getNowTime_EN());
                dictFeeExam.setIdOperate(operateId);
                dictFeeExam.setOperateName(operateName);

                Example example1 = new Example(KpDictFeeExam.class);
                example1.createCriteria().andEqualTo("idFeeItem", dictFeeItem.getIdFeeItem())
                        .andEqualTo("idExamItem", dictExamItemList.get(0).getIdExamItem());
                KpDictFeeExam dictFeeExam1 = dictFeeExamMapper.selectOneByExample(example1);
                if (dictFeeExam1 == null) {
                    int i1 = dictFeeExamMapper.insertSelective(dictFeeExam);
                    if (i1 != 1) {
                        log.error("检查项、收费项关联信息录入失败: {}", examinationItem.getItemName());
                    }
                }
            }
            KpGeneralDictExamItem dictExamItem = dictExamItemList.get(0);
            KpGeneralVocaPatientExamItem vocaPatientExamItem = new KpGeneralVocaPatientExamItem();
            vocaPatientExamItem.setIdPatient(idPatient);
            vocaPatientExamItem.setIdExamItem(dictExamItem.getIdExamItem());
            vocaPatientExamItem.setIdDepart(dictFeeItem.getIdDepart());
            vocaPatientExamItem.setOperateTime(DateUtil8.getNowTime_EN());
            vocaPatientExamItem.setExamItemName(examinationItem.getItemName());
            if ("PACS".equalsIgnoreCase(examinationFormDepartImportBO.getDepartmentType())){
                // 调换描述和检查项值保存位置
                vocaPatientExamItem.setExamItemValue(examinationItem.getItemImageDesc());
                vocaPatientExamItem.setDiagnosticResult(examinationItem.getExamItemValue());
            }else {
                vocaPatientExamItem.setExamItemValue(examinationItem.getExamItemValue());
                vocaPatientExamItem.setDiagnosticResult(examinationItem.getItemImageDesc());
            }

            vocaPatientExamItem.setNote(examinationItem.getExamItemNote());
            vocaPatientExamItem.setInterfaceCode1(examinationItem.getItemCode());
            vocaPatientExamItem.setFeeItemName(dictFeeItem.getFeeItemName());
            vocaPatientExamItem.setRangeValue(examinationItem.getRangeValue());
            vocaPatientExamItem.setUnit(examinationItem.getUnit());
            vocaPatientExamItem.setThirdItemCode(examinationItem.getRptItemCode());
            vocaPatientExamItem.setCheckDoctorNamePic(examinationItem.getCheckDoctorNamePic());
            vocaPatientExamItem.setCheckDoctorName(examinationItem.getCheckDoctorName());
            vocaPatientExamItem.setCheckDate(examinationItem.getCheckDate());
            vocaPatientExamItem.setReviewDoctorNamePic(examinationItem.getReviewDoctorNamePic());
            vocaPatientExamItem.setReviewDoctorName(examinationItem.getReviewDoctorName());
            vocaPatientExamItem.setCheckGroupName(examinationItem.getCheckGroupName());
            vocaPatientExamItem.setImageNumber(examinationItem.getImageNumber());
            vocaPatientExamItem.setCheckNumber(examinationItem.getCheckNumber());
            if (StrUtil.isNotBlank(examinationItem.getItemAbnormalFlag())) {
                vocaPatientExamItem.setLisTag(examinationItem.getItemAbnormalFlag());
                vocaPatientExamItem.setIdSevereLevel(3);
            }
            //查询业务收费项id
            Example example1 = new Example(KpGeneralVocaPatientFeeItem.class);
            example1.createCriteria().andEqualTo("idPatient", idPatient)
                    .andEqualTo("feeItemName", dictFeeItem.getFeeItemName());
            List<KpGeneralVocaPatientFeeItem> vocaPatientFeeItemList = vocaPatientFeeItemMapper.selectByExample(example1);
            if (CollUtil.isNotEmpty(vocaPatientFeeItemList)) {
                vocaPatientExamItem.setIdPatientFeeItem(vocaPatientFeeItemList.get(0).getIdPatientFeeItem());
            } else {
                log.error("检查项信息录入失败: {}，未找到对应的收费项：{}", examinationItem.getItemName(),dictFeeItem.getFeeItemName());
                continue;
            }
            int i = vocaPatientExamItemMapper.insertSelective(vocaPatientExamItem);
            if (i != 1) {
                log.error("检查项信息录入失败: {}", examinationItem.getItemName());
                return;
            } else {
                log.info("检查项信息录入成功：{}", examinationItem.getItemName());
            }
            // 查询检查项id
            Integer idPatientExamItem = null;
            Example example2 = new Example(KpGeneralVocaPatientExamItem.class);
            example2.createCriteria().andEqualTo("idPatient", idPatient)
                    .andEqualTo("examItemName", dictExamItem.getExamItemName())
                    .andEqualTo("idPatientFeeItem", vocaPatientExamItem.getIdPatientFeeItem());

            List<KpGeneralVocaPatientExamItem> oldVocaPatientExamItemList = vocaPatientExamItemMapper.selectByExample(example2);

            if (CollUtil.isNotEmpty(oldVocaPatientExamItemList)) {
                idPatientExamItem = oldVocaPatientExamItemList.get(0).getIdPatientExamItem();
            }
            if (null == idPatientExamItem) {
                log.error("检查项信息录入失败: {}", examinationItem.getItemName());
                continue;
            }
            // 如果属于pacs科室
            if ("PACS".equalsIgnoreCase(examinationFormDepartImportBO.getDepartmentType())) {
                KpVocaPatientExamItemSign vocapatientexamitemsign = new KpVocaPatientExamItemSign();
                vocapatientexamitemsign.setIdPatient(idPatient);
                vocapatientexamitemsign.setIdPatientExamItem(idPatientExamItem);
                vocapatientexamitemsign.setExamItemSignName(examinationItem.getItemName());
                vocapatientexamitemsign.setSignValue(examinationItem.getItemImageDesc());
                vocapatientexamitemsign.setIdSevereLevel(0);
                vocapatientexamitemsign.setOperateTime(DateUtil8.getNowTime_EN());
                vocaPatientExamItemSignMapper.insertSelective(vocapatientexamitemsign);
            }
            List<KpExamItemCheckUrl> examItemCheckUrls = examinationItem.getExamItemCheckUrls();
            if (CollUtil.isEmpty(examItemCheckUrls)) {
                continue;
            }
            for (KpExamItemCheckUrl checkUrlItem : examItemCheckUrls) {
                if (StrUtil.isBlank(checkUrlItem.getExamCheckFileUrl())) {
                    continue;
                }
                String url = checkUrlItem.getExamCheckFileUrl();
                if (!Objects.equals(examinationItem.getIsCalendarData(), 1)){
                    // 历年数据不拉图片
                    url = saveSmb(checkUrlItem.getExamCheckFileUrl());
                }
                KpVocaPatientExamItemPicture examitemPicture = new KpVocaPatientExamItemPicture();
                examitemPicture.setIdPatient(vocaPatientExamItem.getIdPatient());
                examitemPicture.setIdPatientExamItem(idPatientExamItem);
                examitemPicture.setIdDepart(vocaPatientExamItem.getIdDepart());
                examitemPicture.setPictureUrl(url);
                examitemPicture.setCollectionTime(DateUtil.now());
                examitemPicture.setFileFrom(1);
                examitemPicture.setIsState("1");
                if (StrUtil.isNotBlank(checkUrlItem.getExamCheckFileType())) {
                    examitemPicture.setFileType(Integer.valueOf(checkUrlItem.getExamCheckFileType()));
                }
                vocaPatientExamItemPictureMapper.insertSelective(examitemPicture);

                List<KpVocaPatientExamItemPictureConvert> vocaPatientExamItemPictureConvertList = new ArrayList<>();
                KpVocaPatientExamItemPictureConvert vocaPatientExamItemPictureConvert = new KpVocaPatientExamItemPictureConvert();
                vocaPatientExamItemPictureConvert.setPictureCode(url);
                vocaPatientExamItemPictureConvert.setPictureUrl(url);
                KpOperate operate = new KpOperate();
                operate.setIdOperate(operateId);
                operate.setOperateName(operateName);
                vocaPatientExamItemPictureConvertList.add(form(vocaPatientExamItemPictureConvert, examitemPicture, operate));
                vocaPatientExamItemPictureConvertMapper.batchInsert(vocaPatientExamItemPictureConvertList);
            }
        }
    }

    private KpVocaPatientExamItemPictureConvert form(KpVocaPatientExamItemPictureConvert vocaPatientExamItemPictureConvert, KpVocaPatientExamItemPicture vocaPatientExamItemPicture,KpOperate operate) {
        vocaPatientExamItemPictureConvert.setIdDepart(vocaPatientExamItemPicture.getIdDepart());
        vocaPatientExamItemPictureConvert.setIdPatient(vocaPatientExamItemPicture.getIdPatient());
        vocaPatientExamItemPictureConvert.setIdPatientExamItem(vocaPatientExamItemPicture.getIdPatientExamItem());
        vocaPatientExamItemPictureConvert.setIdOperate(operate.getIdOperate());
        vocaPatientExamItemPictureConvert.setOperateName(operate.getOperateName());
        vocaPatientExamItemPictureConvert.setOperateTime(DateUtil8.getNowTime_EN());
        vocaPatientExamItemPictureConvert.setIsState(1);
        vocaPatientExamItemPictureConvert.setFileFrom(2);
        vocaPatientExamItemPicture.setFileType(vocaPatientExamItemPicture.getFileType());
        vocaPatientExamItemPictureConvert.setIdExamItemPicture(vocaPatientExamItemPicture.getIdExamItemPicture());
        return vocaPatientExamItemPictureConvert;
    }

    public void setPatientInfo(KpPatientInfoRequest patientInfoRequest, KpExaminationFormImportBO examinationFormImportBO) {
        // 体检人信息
        if (StrUtil.isBlank(patientInfoRequest.getPatientName())) {
            throw new MyBusinessException(-1,"体检人姓名不能空");
        }
        if (StrUtil.isBlank(patientInfoRequest.getPatientCode())) {
            throw new MyBusinessException(-1,"体检人编号不能空");
        }
        if (StrUtil.isBlank(patientInfoRequest.getAge())) {
            throw new MyBusinessException(-1,"体检人年龄不能空");
        }
        if (!NumberUtil.isNumber(patientInfoRequest.getAge())) {
            throw new MyBusinessException(-1,"体检人年龄不能为非数字");
        }
        if (StrUtil.isBlank(patientInfoRequest.getGender())) {
            throw new MyBusinessException(-1,"体检人性别不能为空");
        }
        if (CollUtil.isEmpty(patientInfoRequest.getDeptInfos())){
            throw new MyBusinessException(-1,"科室数据不能为空");
        }
        // List<KpGeneralDictUser> dictUsers = dictDataService.userListByCache();
        List<KpGeneralDictUser> dictUsers = Lists.newArrayList();
        Map<String, KpGeneralDictUser> userMap = dictUsers.stream().filter(t->StrUtil.isNotBlank(t.getThirdIdUser()))
                .collect(Collectors.toMap(KpGeneralDictUser::getThirdIdUser, Function.identity(), (v1, v2) -> v1));
        Map<String, KpGeneralDictUser> userNameMap = dictUsers.stream().filter(t->StrUtil.isNotBlank(t.getUsername()))
                .collect(Collectors.toMap(KpGeneralDictUser::getUsername, Function.identity(), (v1, v2) -> v1));

        Example example = new Example(KpSysCodeType.class);
        example.createCriteria().andEqualTo("parentTypeCode", "physical:types");
        List<KpSysCodeType> physicalList = sysCodeTypeMapper.selectByExample(example);
        Map<String, String> physicalNameMap = physicalList.stream().collect(Collectors.toMap(KpSysCodeType::getTypeName, KpSysCodeType::getTypeCode, (v1, v2) -> v1));

        examinationFormImportBO.setStatus(patientInfoRequest.getStatus());
        if (physicalNameMap.containsKey(patientInfoRequest.getPhysicalTypeName())){
            examinationFormImportBO.setPhysicalTypes(physicalNameMap.get(patientInfoRequest.getPhysicalTypeName()));
            examinationFormImportBO.setPhysicalTypesName(patientInfoRequest.getPhysicalTypeName());
        }else if (StrUtil.isBlank(patientInfoRequest.getPhysicalTypeName())){
            examinationFormImportBO.setPhysicalTypes("physical:types:A");
            examinationFormImportBO.setPhysicalTypesName("健康体检");
        } else {
            String py = Py.codeOf(patientInfoRequest.getPhysicalTypeName());
            String type = "physical:types:weining:" + patientInfoRequest.getPhysicalTypes();
            // 新体检类型写入字典
            physicalNameMap.put(patientInfoRequest.getPhysicalTypeName(), type);
            KpSysCodeType sysCodeType = new KpSysCodeType();
            sysCodeType.setTypeCode(type);
            sysCodeType.setTypeName(patientInfoRequest.getPhysicalTypeName());
            sysCodeType.setDisplayOrder("99");
            sysCodeType.setBriefCode(py);
            sysCodeType.setIsState("1");
            sysCodeType.setIdOperate(1);
            sysCodeType.setOperateName("管理员");
            sysCodeType.setOperateTime(cn.hutool.core.date.DateUtil.format(new Date(), "yyyy-MM-dd HH:mm:ss"));
            sysCodeType.setTypeLevel(2);
            sysCodeType.setParentTypeCode("physical:types");
            sysCodeTypeMapper.insertSelective(sysCodeType);

            examinationFormImportBO.setPhysicalTypes(type);
            examinationFormImportBO.setPhysicalTypesName(patientInfoRequest.getPhysicalTypeName());
        }

        examinationFormImportBO.setPatientLevel(resolvePeopleTypeCode(patientInfoRequest));
        examinationFormImportBO.setHospitalCode(patientInfoRequest.getHospitalCode());
        examinationFormImportBO.setPatientName(patientInfoRequest.getPatientName());
        examinationFormImportBO.setPatientCode(patientInfoRequest.getPatientCode());
        examinationFormImportBO.setPatientIdCard(StrUtil.isBlank(patientInfoRequest.getIdCard()) ? patientInfoRequest.getPatientCode() : patientInfoRequest.getIdCard());
        if(StrUtil.equals("1", patientInfoRequest.getGender())){
            examinationFormImportBO.setPatientGender("1");
        }else if (StrUtil.equals("2", patientInfoRequest.getGender())){
            examinationFormImportBO.setPatientGender("2");
        }else {
            examinationFormImportBO.setPatientGender("0");
        }

        examinationFormImportBO.setPatientPhone(patientInfoRequest.getPhone());
        if (StrUtil.equals("1", patientInfoRequest.getMarried())){
            examinationFormImportBO.setMarriage("2");
        } else if (StrUtil.equals("0", patientInfoRequest.getMarried())) {
            examinationFormImportBO.setMarriage("1");
        }else {
            examinationFormImportBO.setMarriage("0");
        }

        examinationFormImportBO.setUrgentStatus(patientInfoRequest.getUrgentStatus());
        examinationFormImportBO.setInitialReviewStatus(patientInfoRequest.getInitialReviewStatus());

        Integer firstExamCode = userMap.getOrDefault(patientInfoRequest.getFirstInspectionDoctorId(), new KpGeneralDictUser()).getIdUser();
        examinationFormImportBO.setFirstExamCode(firstExamCode == null ? "" : firstExamCode.toString());
        examinationFormImportBO.setFirstExamTime(formatDateTime(patientInfoRequest.getFirstInspectionTime()));
        examinationFormImportBO.setFirstExamName(patientInfoRequest.getFirstInspectionDoctorName());
        Integer finalExamCode = userMap.getOrDefault(patientInfoRequest.getFinalInspectionDoctorId(), new KpGeneralDictUser()).getIdUser();
        examinationFormImportBO.setFinalExamCode(finalExamCode == null ? "" : finalExamCode.toString());
        examinationFormImportBO.setFinalExamTime(formatDateTime(patientInfoRequest.getFinalInspectionTime()));
        examinationFormImportBO.setFinalExamName(patientInfoRequest.getFinalInspectionDoctorName());
        examinationFormImportBO.setRegisterName(patientInfoRequest.getRegisterName());
        examinationFormImportBO.setPatientPic(saveImage(patientInfoRequest.getPatientCode(), patientInfoRequest.getRegisterTime(),"jpg",patientInfoRequest.getPatientPic()));
        if (patientInfoRequest.getPatientPic() != null){
            examinationFormImportBO.setPic(Base64.getDecoder().decode(patientInfoRequest.getPatientPic().replaceAll("\\s+","")));
        }
        examinationFormImportBO.setFirstInspectionDoctorNamePic(userMap.getOrDefault(patientInfoRequest.getFirstInspectionDoctorId(), new KpGeneralDictUser()).getSignPicUrl());
        examinationFormImportBO.setFinalInspectionDoctorNamePic(userMap.getOrDefault(patientInfoRequest.getFinalInspectionDoctorId(), new KpGeneralDictUser()).getSignPicUrl());
        examinationFormImportBO.setDepartment(patientInfoRequest.getPatientDept());
        if (StrUtil.isNotBlank(patientInfoRequest.getIdCard())){
            try {
                String birthDate = IdcardUtil.getBirthDate(patientInfoRequest.getIdCard()).toString("yyyy-MM-dd");
                examinationFormImportBO.setPatientBirthDate(birthDate);
            }catch (Exception e){
                log.info("解析出身日期失败：{}", e.getMessage());
            }
        }
        examinationFormImportBO.setMedicalHistory(patientInfoRequest.getMedicalHistory());
        String registerTime = patientInfoRequest.getRegisterTime();
        String startExamTime = patientInfoRequest.getStartExamTime();
        String checkFinishTime = patientInfoRequest.getCheckFinishTime();
        if (StrUtil.isNotBlank(registerTime)) {
            registerTime = formatDateTime(registerTime);
        }
        if (StrUtil.isNotBlank(startExamTime)) {
            startExamTime = formatDateTime(startExamTime);
        }
        if (StrUtil.isNotBlank(checkFinishTime)) {
            checkFinishTime = formatDateTime(checkFinishTime);
        }
        //科室信息
        List<KpDeptInfoRequest> deptInfos = patientInfoRequest.getDeptInfos();
        examinationFormImportBO.setAge(patientInfoRequest.getAge());
        examinationFormImportBO.setRegisterTime(registerTime);
        examinationFormImportBO.setStartExamTime(startExamTime);
        examinationFormImportBO.setCheckFinishTime(StrUtil.isBlank(checkFinishTime) ? DateUtil.now() : checkFinishTime);
        examinationFormImportBO.setThirdUniquePatientNumber(patientInfoRequest.getUniquePatientNumber());
        examinationFormImportBO.setOrderCode(patientInfoRequest.getOrderCode());
        if (patientInfoRequest.getOrgInfo() != null) {
            examinationFormImportBO.setOrgId(patientInfoRequest.getOrgInfo().getOrgId());
            examinationFormImportBO.setOrgName(patientInfoRequest.getOrgInfo().getOrgName());
        }
        examinationFormImportBO.setIdGroup(patientInfoRequest.getGroupCode());


        List<KpExaminationFormDepartImportBO> hospitalDepartmentList = new ArrayList<>();

        for (KpDeptInfoRequest deptInfo : deptInfos) {
            if (StrUtil.isBlank(deptInfo.getDeptId())) {
                throw new MyBusinessException(-1,"科室id不能为空");
            }
            if (StrUtil.isBlank(deptInfo.getDeptName())) {
                throw new MyBusinessException(-1,"科室名称不能为空");
            }
            KpExaminationFormDepartImportBO examinationFormDepartImportBO = new KpExaminationFormDepartImportBO();
            String departmentCode = StrUtil.isBlank(deptInfo.getDeptId()) ? deptInfo.getDeptCode() : deptInfo.getDeptId();
            examinationFormDepartImportBO.setDepartmentCode(StrUtil.trim(departmentCode));
            examinationFormDepartImportBO.setDepartmentName(deptInfo.getDeptName());
            examinationFormDepartImportBO.setDoctorCode(deptInfo.getDoctorCode());
            examinationFormDepartImportBO.setIsCheck(deptInfo.getIsCheck());
            if ("PACS".equalsIgnoreCase(deptInfo.getDepartType())) {
                examinationFormDepartImportBO.setDepartmentType("PACS");
            } else if ("LIS".equalsIgnoreCase(deptInfo.getDepartType())) {
                examinationFormDepartImportBO.setDepartmentType("LIS");
            } else {
                log.error("科室类型不匹配: {}",deptInfo.getDepartType());
                examinationFormDepartImportBO.setDepartmentType("OTHER");
            }
            examinationFormDepartImportBO.setDepartmentSummary(deptInfo.getSummary());
            examinationFormDepartImportBO.setDepartmentSummaryTime(formatDateTime(deptInfo.getSummaryTime()));
            examinationFormDepartImportBO.setDisplayOrder(deptInfo.getSortNo());
            // 收费项
            setFeeItems(userNameMap, patientInfoRequest.getPatientCode(), deptInfo, examinationFormDepartImportBO);
            mergePacsSingleExamFeeItems(patientInfoRequest.getPatientCode(), examinationFormDepartImportBO);
            hospitalDepartmentList.add(examinationFormDepartImportBO);
        }
        examinationFormImportBO.setHospitalDepartmentList(hospitalDepartmentList);
        examinationFormImportBO.setConclusionAndSuggest(patientInfoRequest.getConclusionAndSuggest());
        examinationFormImportBO.setHealthGuidance(patientInfoRequest.getHealthGuidance());
        examinationFormImportBO.setThirdReportMd5(patientInfoRequest.getThirdReportMd5());
    }

    private Integer resolvePeopleTypeCode(KpPatientInfoRequest patientInfoRequest) {
        String physicalTypeName = normalizePeopleTypeName(patientInfoRequest.getPhysicalTypeName());
        if (StrUtil.isBlank(physicalTypeName)) {
            return null;
        }

        Example example = new Example(KpSysCodeType.class);
        example.createCriteria()
                .andEqualTo("parentTypeCode", "peopleType")
                .andEqualTo("typeName", physicalTypeName);
        KpSysCodeType peopleType = sysCodeTypeMapper.selectOneByExample(example);
        if (peopleType != null) {
            return parsePeopleTypeCode(peopleType.getTypeCode(), physicalTypeName);
        }

        synchronized (PEOPLE_TYPE_LOCK) {
            Example peopleTypeExample = new Example(KpSysCodeType.class);
            peopleTypeExample.createCriteria().andEqualTo("parentTypeCode", "peopleType");
            List<KpSysCodeType> peopleTypes = sysCodeTypeMapper.selectByExample(peopleTypeExample);
            int nextTypeCode = calculateNextPeopleTypeCode(peopleTypes);

            Example checkExample = new Example(KpSysCodeType.class);
            checkExample.createCriteria()
                    .andEqualTo("parentTypeCode", "peopleType")
                    .andEqualTo("typeName", physicalTypeName);
            KpSysCodeType existingPeopleType = sysCodeTypeMapper.selectOneByExample(checkExample);
            if (existingPeopleType != null) {
                return parsePeopleTypeCode(existingPeopleType.getTypeCode(), physicalTypeName);
            }

            KpSysCodeType sysCodeType = new KpSysCodeType();
            sysCodeType.setTypeCode(String.valueOf(nextTypeCode));
            sysCodeType.setTypeName(physicalTypeName);
            sysCodeType.setDisplayOrder("99");
            sysCodeType.setBriefCode(Py.codeOf(physicalTypeName));
            sysCodeType.setIsState("1");
            sysCodeType.setIdOperate(1);
            sysCodeType.setOperateName("管理员");
            sysCodeType.setOperateTime(cn.hutool.core.date.DateUtil.format(new Date(), "yyyy-MM-dd HH:mm:ss"));
            sysCodeType.setTypeLevel(2);
            sysCodeType.setParentTypeCode("peopleType");
            sysCodeTypeMapper.insertSelective(sysCodeType);
            return nextTypeCode;
        }
    }

    private String normalizePeopleTypeName(String physicalTypeName) {
        String normalizedName = StrUtil.trim(physicalTypeName);
        return StrUtil.isBlank(normalizedName) ? null : normalizedName;
    }

    private Integer calculateNextPeopleTypeCode(List<KpSysCodeType> peopleTypes) {
        return peopleTypes.stream()
                .map(KpSysCodeType::getTypeCode)
                .filter(StrUtil::isNumeric)
                .mapToInt(Integer::parseInt)
                .max()
                .orElse(0) + 1;
    }

    private Integer parsePeopleTypeCode(String typeCode, String physicalTypeName) {
        if (!StrUtil.isNumeric(typeCode)) {
            throw new MyBusinessException(-1, "peopleType编码不是纯数字: " + physicalTypeName);
        }
        return Integer.parseInt(typeCode);
    }

    private String saveImage(String fileName, String date, String fileType, String base64) {
        if (StrUtil.isBlank(base64)){
            return "";
        }
        if (StrUtil.isBlank(date)){
            date = "20000101";
        }else {
            date = DateUtil.parse(date).toString("yyyyMMdd");
        }

        String filePath = StrUtil.format("{}/{}/{}.{}", localDir, date, fileName, fileType);
        if (!Files.exists(Paths.get(filePath))) {
            byte[] decodedBytes = Base64.getDecoder().decode(base64.replaceAll("\\s+",""));
            FileUtil.writeBytes(decodedBytes, filePath);
        }

        return StrUtil.format("{}/staticfiles/{}/{}.{}", weiningApiProperties.getFileHost(), date, fileName, fileType);
    }

    private String formatDateTime(String dateTime) {
        if (StrUtil.isBlank(dateTime)){
            return "";
        }
        // 定义输入和输出的日期时间格式
        try {
            return DateUtil.parse(dateTime, "yyyyMMddHH:mm:ss", "yyyy/MM/dd HH:mm:ss", "yyyy-MM-dd HH:mm")
                    .toString("yyyy-MM-dd HH:mm:ss");
        } catch (Exception e) {

        }
        try {
            return DateUtil.parse(dateTime).toString("yyyy-MM-dd HH:mm:ss");
        } catch (Exception e) {
            log.error("解析时间异常：{}, {}" ,dateTime , e.getMessage());
            return "";
        }
    }

    private void setFeeItems(Map<String, KpGeneralDictUser> userNameMap, String patientCode, KpDeptInfoRequest deptInfo, KpExaminationFormDepartImportBO examinationFormDepartImportBO) {
        List<KpFeeItemInfoRequest> feeItemInfos = deptInfo.getFeeItemInfos();
        if (CollUtil.isEmpty(feeItemInfos)) {
            return;
        }
        List<KpExaminationFormFeeItemImportBO> examinationFormFeeItemImportBOS = new ArrayList<>();
        for (KpFeeItemInfoRequest feeItemInfo : feeItemInfos) {

            KpExaminationFormFeeItemImportBO examinationFormFeeItemImportBO = new KpExaminationFormFeeItemImportBO();

            if (StrUtil.isBlank(feeItemInfo.getFeeItemId())) {
                throw new MyBusinessException(-1,"收费项id不能为空");
            }
            if (StrUtil.isBlank(feeItemInfo.getFeeItemName())) {
                throw new MyBusinessException(-1,"收费项名称不能为空");
            }
            examinationFormFeeItemImportBO.setFeeItemCode(StrUtil.isNotBlank(feeItemInfo.getFeeItemCode())
                    ? StrUtil.trim(feeItemInfo.getFeeItemCode())
                    : feeItemInfo.getFeeItemId());
            examinationFormFeeItemImportBO.setFeeItemName(feeItemInfo.getFeeItemName());
            examinationFormFeeItemImportBO.setIsState(feeItemInfo.getIsState());
            // 收费项小结优先用 fee 自身；为空时回退科室小结（卫宁通常只给科室小结，且科室下通常仅一个收费项）。
            examinationFormFeeItemImportBO.setSummary(
                    StrUtil.isNotBlank(feeItemInfo.getSummary())
                            ? feeItemInfo.getSummary()
                            : examinationFormDepartImportBO.getDepartmentSummary());
            examinationFormFeeItemImportBO.setCheckDate(formatDateTime(feeItemInfo.getCheckDate()));
            String checkDoctorNamePic = StrUtil.format("{}_{}_CheckDoctorNamePic", patientCode, feeItemInfo.getFeeItemId());
            examinationFormFeeItemImportBO.setCheckDoctorNamePic(userNameMap.getOrDefault(feeItemInfo.getReviewDoctorName(), new KpGeneralDictUser()).getSignPicUrl());
            examinationFormFeeItemImportBO.setCheckDoctorName(feeItemInfo.getCheckDoctorName());
            examinationFormFeeItemImportBO.setReviewDoctorName(feeItemInfo.getReviewDoctorName());
            String reviewDoctorNamePic = StrUtil.format("{}_{}_ReviewDoctorNamePic", patientCode, feeItemInfo.getFeeItemId());
            examinationFormFeeItemImportBO.setReviewDoctorNamePic(userNameMap.getOrDefault(feeItemInfo.getReviewDoctorName(), new KpGeneralDictUser()).getSignPicUrl());
            examinationFormFeeItemImportBO.setDisplayOrder(feeItemInfo.getSortNo());
            examinationFormFeeItemImportBO.setIsCheck(examinationFormDepartImportBO.getIsCheck());
            examinationFormFeeItemImportBO.setDeclined(feeItemInfo.getDeclined());
            examinationFormFeeItemImportBO.setForceEnd(feeItemInfo.getForceEnd());
            // 设置检查项
            setExamItems(userNameMap, patientCode, feeItemInfo, examinationFormFeeItemImportBO, examinationFormDepartImportBO);
            examinationFormFeeItemImportBOS.add(examinationFormFeeItemImportBO);
        }
        examinationFormDepartImportBO.setExaminationFormFeeItemImportBOList(examinationFormFeeItemImportBOS);
    }

    private void setExamItems(Map<String, KpGeneralDictUser> userNameMap, String patientCode, KpFeeItemInfoRequest feeItemInfoRequest, KpExaminationFormFeeItemImportBO examinationFormFeeItemImportBO, KpExaminationFormDepartImportBO examinationFormDepartImportBO) {

        List<KpExaminationFormItemImportBO> examinationFormItemImportBOS = new ArrayList<>();

        List<KpExamItemInfoRequest> examItemInfos = feeItemInfoRequest.getExamItemInfos();
        if (CollUtil.isEmpty(examItemInfos)) {
            return;
        }

        for (KpExamItemInfoRequest examItemInfo : examItemInfos) {
            KpExaminationFormItemImportBO examinationFormItemImportBO = new KpExaminationFormItemImportBO();
            if (StrUtil.isBlank(examItemInfo.getExamItemId())) {
                throw new MyBusinessException(-1,"检查项id不能为空");
            }
            if (StrUtil.isBlank(examItemInfo.getExamItemName())) {
                throw new MyBusinessException(-1,"检查项名称不能为空");
            }
            examinationFormItemImportBO.setItemCode(examItemInfo.getExamItemId());
            examinationFormItemImportBO.setItemName(examItemInfo.getExamItemName());
            examinationFormItemImportBO.setItemCheckResult(StrUtil.isBlank(examItemInfo.getExamItemValue()) ? examItemInfo.getExamItemSummary() : examItemInfo.getExamItemValue());
            examinationFormItemImportBO.setExamItemValue(examItemInfo.getExamItemValue());
            examinationFormItemImportBO.setExamItemSummary(examItemInfo.getExamItemSummary());
            log.info("【setExamItems】科室类型={}，收费项={}，检查项={}，examItemValue={}，examItemSummary={}",
                    examinationFormDepartImportBO.getDepartmentType(),
                    examinationFormFeeItemImportBO.getFeeItemName(),
                    examItemInfo.getExamItemName(),
                    StrUtil.sub(examItemInfo.getExamItemValue(), 0, 50),
                    examItemInfo.getExamItemSummary());
            examinationFormItemImportBO.setRangeValue(examItemInfo.getRangeValue());
            if (StrUtil.equals(examinationFormDepartImportBO.getDepartmentType(), "PACS")){
                examinationFormItemImportBO.setItemImageDesc(examItemInfo.getExamItemView());// 影像描述
            }
            examinationFormItemImportBO.setCheckDate(formatDateTime(examItemInfo.getCheckDate()));
            String checkDoctorNamePic = StrUtil.format("{}_{}_CheckDoctorNamePic", patientCode, examItemInfo.getExamItemId());
            examinationFormItemImportBO.setCheckDoctorNamePic(userNameMap.getOrDefault(examItemInfo.getCheckDoctorName(), new KpGeneralDictUser()).getSignPicUrl());
            examinationFormItemImportBO.setCheckDoctorName(examItemInfo.getCheckDoctorName());
            examinationFormItemImportBO.setReviewDoctorName(examItemInfo.getReviewDoctorName());
            String reviewDoctorNamePic = StrUtil.format("{}_{}_ReviewDoctorNamePic", patientCode, examItemInfo.getExamItemId());
            examinationFormItemImportBO.setReviewDoctorNamePic(userNameMap.getOrDefault(examItemInfo.getReviewDoctorName(), new KpGeneralDictUser()).getSignPicUrl());
            examinationFormItemImportBO.setImageNumber(examItemInfo.getImageNumber());
            examinationFormItemImportBO.setCheckGroupName(examItemInfo.getCheckGroupName());
            examinationFormItemImportBO.setCheckNumber(examItemInfo.getCheckNumber());
            examinationFormItemImportBO.setExamItemNote(examItemInfo.getExamItemNote());
            examinationFormItemImportBO.setItemAbnormalFlag(examItemInfo.getExamItemLisTag());
            examinationFormItemImportBO.setAbnormalFlag(examItemInfo.getAbnormalFlag());
            examinationFormItemImportBO.setRangeMinValue(examItemInfo.getRangeMinValue());
            examinationFormItemImportBO.setRangeMaxValue(examItemInfo.getRangeMaxValue());
            examinationFormItemImportBO.setDisplayOrder(examItemInfo.getSortNo());
            //查找字典维护的单位，如果维护了取维护的
            Example example = new Example(KpGeneralDictExamItem.class);
            example.createCriteria().andEqualTo("examItemName", examItemInfo.getExamItemName());
            List<KpGeneralDictExamItem> dictExamItemList = dictExamItemMapper.selectByExample(example);
            if (CollUtil.isNotEmpty(dictExamItemList)) {
                KpGeneralDictExamItem dictExamItem = dictExamItemList.get(0);
                if (StrUtil.isNotBlank(dictExamItem.getUnit())) {
                    examinationFormItemImportBO.setUnit(dictExamItem.getUnit());
                } else {
                    examinationFormItemImportBO.setUnit(examItemInfo.getUnit());
                }
            } else {
                examinationFormItemImportBO.setUnit(examItemInfo.getUnit());
            }
            Integer danger = 2;
            if (StrUtil.equals("1", examItemInfo.getDanger())) {
                danger = 1;
            }
            examinationFormItemImportBO.setDanger(danger);
            examinationFormItemImportBO.setExamItemOperateName(examItemInfo.getExamItemOperateName());
            examinationFormItemImportBO.setExamItemOperateTime(formatDateTime(examItemInfo.getExamItemOperateTime()));

            if (CollUtil.isNotEmpty(examItemInfo.getExamItemCheckUrls())){
                for (KpExamItemCheckUrl examItemCheckUrl : examItemInfo.getExamItemCheckUrls()) {
                    examItemCheckUrl.setExamCheckFileType(getFileTypeByUrl(examItemCheckUrl.getExamCheckFileUrl()));
                }
            }
            examinationFormItemImportBO.setExamItemCheckUrls(examItemInfo.getExamItemCheckUrls());
            examinationFormItemImportBOS.add(examinationFormItemImportBO);
        }
        examinationFormFeeItemImportBO.setExaminationItemList(examinationFormItemImportBOS);
    }

    private void mergePacsSingleExamFeeItems(String patientCode, KpExaminationFormDepartImportBO departImportBO) {
        if (departImportBO == null || !"PACS".equalsIgnoreCase(departImportBO.getDepartmentType())) {
            return;
        }
        List<KpExaminationFormFeeItemImportBO> feeItemList = departImportBO.getExaminationFormFeeItemImportBOList();
        if (CollUtil.isEmpty(feeItemList) || feeItemList.size() < 2) {
            return;
        }

        Map<String, List<KpExaminationFormFeeItemImportBO>> mergeGroupMap = new LinkedHashMap<>();
        for (KpExaminationFormFeeItemImportBO feeItem : feeItemList) {
            String mergeKey = buildPacsFeeItemMergeKey(feeItem);
            if (StrUtil.isBlank(mergeKey)) {
                continue;
            }
            mergeGroupMap.computeIfAbsent(mergeKey, key -> new ArrayList<>()).add(feeItem);
        }

        if (mergeGroupMap.values().stream().noneMatch(group -> group.size() > 1)) {
            return;
        }

        List<KpExaminationFormFeeItemImportBO> mergedFeeItemList = new ArrayList<>();
        Set<String> handledMergeKeys = new HashSet<>();
        for (KpExaminationFormFeeItemImportBO feeItem : feeItemList) {
            String mergeKey = buildPacsFeeItemMergeKey(feeItem);
            if (StrUtil.isBlank(mergeKey)) {
                mergedFeeItemList.add(feeItem);
                continue;
            }
            List<KpExaminationFormFeeItemImportBO> sameGroupFeeItems = mergeGroupMap.get(mergeKey);
            if (sameGroupFeeItems == null || sameGroupFeeItems.size() <= 1) {
                mergedFeeItemList.add(feeItem);
                continue;
            }
            if (!handledMergeKeys.add(mergeKey)) {
                continue;
            }
            KpExaminationFormFeeItemImportBO mergedFeeItem = buildMergedPacsFeeItem(patientCode, departImportBO, sameGroupFeeItems);
            mergedFeeItemList.add(mergedFeeItem);
        }
        departImportBO.setExaminationFormFeeItemImportBOList(mergedFeeItemList);
    }

    private String buildPacsFeeItemMergeKey(KpExaminationFormFeeItemImportBO feeItem) {
        KpExaminationFormItemImportBO examItem = getOnlyExamItem(feeItem);
        String pacsResult = getPacsMergeResult(examItem);
        if (examItem == null || StrUtil.isBlank(examItem.getItemName()) || StrUtil.isBlank(pacsResult)) {
            return null;
        }
        // 不以收费项名区分：卫宁合项场景下收费项名不同但检查项名+结果相同，应合并
        return StrUtil.trim(examItem.getItemName()) + "\u0001" + StrUtil.trim(pacsResult);
    }

    private String getPacsMergeResult(KpExaminationFormItemImportBO examItem) {
        if (examItem == null) {
            return null;
        }
        return StrUtil.isNotBlank(examItem.getItemImageDesc()) ? examItem.getItemImageDesc() : examItem.getExamItemValue();
    }

    private KpExaminationFormItemImportBO getOnlyExamItem(KpExaminationFormFeeItemImportBO feeItem) {
        if (feeItem == null || feeItem.getExaminationItemList() == null || feeItem.getExaminationItemList().size() != 1) {
            return null;
        }
        return feeItem.getExaminationItemList().get(0);
    }

    private KpExaminationFormFeeItemImportBO buildMergedPacsFeeItem(String patientCode,
                                                                  KpExaminationFormDepartImportBO departImportBO,
                                                                  List<KpExaminationFormFeeItemImportBO> sameGroupFeeItems) {
        KpExaminationFormFeeItemImportBO mergedFeeItem = sameGroupFeeItems.get(0);
        KpExaminationFormItemImportBO mergedExamItem = getOnlyExamItem(mergedFeeItem);
        // 合并后收费项名必须用检查项名（合项名），不能沿用组内某一原收费项名
        String newFeeItemName = mergedExamItem == null ? "" : StrUtil.trim(mergedExamItem.getItemName());
        if (StrUtil.isBlank(newFeeItemName)) {
            newFeeItemName = StrUtil.trim(mergedFeeItem.getFeeItemName());
        }
        String newFeeItemCode = buildMergedPacsFeeItemCode(patientCode, departImportBO, newFeeItemName);
        List<KpExamItemCheckUrl> mergedCheckUrls = mergeExamItemCheckUrls(sameGroupFeeItems);
        String mergedFeeGroups = sameGroupFeeItems.stream()
                .map(KpExaminationFormFeeItemImportBO::getFeeItemCode)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.joining(","));
        String originalFeeItemLog = buildMergedOriginalFeeItemLog(sameGroupFeeItems);

        mergedFeeItem.setFeeItemName(newFeeItemName);
        mergedFeeItem.setFeeItemCode(newFeeItemCode);
        mergedFeeItem.setFeeGroups(mergedFeeGroups);
        if (mergedExamItem != null) {
            mergedExamItem.setExamItemCheckUrls(mergedCheckUrls);
            mergedFeeItem.setExaminationItemList(Collections.singletonList(mergedExamItem));
        }

        log.info("【PACS收费项合并】体检号={}，科室={}，检查项={}，原收费项={}，新收费项={}，新编码={}，图片数={}",
                patientCode,
                departImportBO.getDepartmentName(),
                newFeeItemName,
                originalFeeItemLog,
                newFeeItemName,
                newFeeItemCode,
                mergedCheckUrls.size());
        return mergedFeeItem;
    }

    private String buildMergedPacsFeeItemCode(String patientCode, KpExaminationFormDepartImportBO departImportBO, String newFeeItemName) {
        String rawCode = Py.codeOf(newFeeItemName);
        String englishCode = rawCode == null ? "" : rawCode.replaceAll("[^A-Za-z]", "").toUpperCase();
        if (StrUtil.isBlank(englishCode)) {
            throw new MyBusinessException(-1, StrUtil.format("体检号{}，科室{}，PACS合并收费项{}生成英文编码为空",
                    patientCode, departImportBO == null ? "" : departImportBO.getDepartmentName(), newFeeItemName));
        }
        return englishCode.length() > 10 ? englishCode.substring(0, 10) : englishCode;
    }

    private String briefCodeOf(String name) {
        String code = Py.codeOf(name);
        if (StrUtil.isBlank(code)) {
            return code;
        }
        return code.length() > 50 ? code.substring(0, 50) : code;
    }

    private List<KpExamItemCheckUrl> mergeExamItemCheckUrls(List<KpExaminationFormFeeItemImportBO> sameGroupFeeItems) {
        List<KpExamItemCheckUrl> mergedCheckUrls = new ArrayList<>();
        Set<String> mergedUrlSet = new HashSet<>();
        for (KpExaminationFormFeeItemImportBO feeItem : sameGroupFeeItems) {
            KpExaminationFormItemImportBO examItem = getOnlyExamItem(feeItem);
            if (examItem == null || CollUtil.isEmpty(examItem.getExamItemCheckUrls())) {
                continue;
            }
            for (KpExamItemCheckUrl checkUrl : examItem.getExamItemCheckUrls()) {
                if (checkUrl == null || StrUtil.isBlank(checkUrl.getExamCheckFileUrl())) {
                    continue;
                }
                if (mergedUrlSet.add(checkUrl.getExamCheckFileUrl())) {
                    mergedCheckUrls.add(checkUrl);
                }
            }
        }
        return mergedCheckUrls;
    }

    private String buildMergedOriginalFeeItemLog(List<KpExaminationFormFeeItemImportBO> sameGroupFeeItems) {
        return sameGroupFeeItems.stream()
                .map(feeItem -> StrUtil.format("{}:{}", feeItem.getFeeItemCode(), feeItem.getFeeItemName()))
                .collect(Collectors.joining(","));
    }

    private String saveSmb(String examCheckFileUrl) {
        if (StrUtil.isBlank(examCheckFileUrl)) {
            return null;
        }

        // 已经是HTTP URL（OCR增强阶段已转换过），直接返回，避免重复处理
        if (StrUtil.startWithIgnoreCase(examCheckFileUrl, "http://")
                || StrUtil.startWithIgnoreCase(examCheckFileUrl, "https://")) {
            return examCheckFileUrl;
        }

        // 0. 先查缓存，避免重复处理相同的URL
        if (SMB_URL_CACHE.containsKey(examCheckFileUrl)) {
            String cachedUrl = SMB_URL_CACHE.get(examCheckFileUrl);
            log.debug("[saveSmb] 命中缓存，跳过处理: {}", examCheckFileUrl);
            return StrUtil.blankToDefault(cachedUrl, null);
        }

        // 1. UNC 路径转 SMB URL：反斜杠 → 正斜杠 → 折叠连续斜杠 → 补 smb: 前缀
        // \\\\isilon.eastrj.com\\TJ_REPORT\\xxx.jpg
        // → smb://isilon.eastrj.com/TJ_REPORT/xxx.jpg
        String normalized = examCheckFileUrl.replace("\\", "/").replaceAll("/{2,}", "/");
        String smbUrl = "smb:/".concat(normalized);

        // 2. 提取域名之后的完整相对路径（跳过 smb://host/ 部分）
        // smb://isilon.eastrj.com/TJ_REPORT/体检图片/2025/8/7/xxx.jpg
        // → TJ_REPORT/体检图片/2025/8/7/xxx.jpg
        int pathStart = smbUrl.indexOf("/", "smb://".length());
        if (pathStart < 0) {
            log.warn("[saveSmb] SMB URL格式异常，无法提取路径: {}", smbUrl);
            SMB_URL_CACHE.put(examCheckFileUrl, ""); // 缓存失败结果，避免重试
            return null;
        }
        String relativePath = smbUrl.substring(pathStart + 1); // 去掉开头的 /

        // 3. 构建本地路径，先检查本地缓存（提前到网络请求之前，避免不必要的 SMB 连接）
        String filePath = StrUtil.format("{}/{}/{}", localDir, "wj", relativePath);
        File localFile = new File(filePath);

        if (localFile.exists() && localFile.isFile() && localFile.length() > 0) {
            String httpUrl = weiningApiProperties.getFileHost() + "/staticfiles/wj/" + relativePath;
            SMB_URL_CACHE.put(examCheckFileUrl, httpUrl); // 缓存结果
            log.info("[saveSmb] 本地文件已存在，跳过SMB下载: {}", httpUrl);
            return httpUrl;
        }

        log.info("[saveSmb] 开始下载SMB文件: {}", smbUrl);

        // 4. 连接 SMB 下载文件
        try {

            CIFSContext baseContext = SingletonContext.getInstance();
            CIFSContext authContext = baseContext.withCredentials(
                    new NtlmPasswordAuthenticator(
                            weiningApiProperties.getSmbDomain(),
                            weiningApiProperties.getSmbUserName(),
                            weiningApiProperties.getSmbPassWord()));
            SmbFile smbFile = new SmbFile(smbUrl, authContext);

            if (!smbFile.exists() || !smbFile.isFile()) {
                log.warn("[saveSmb] SMB文件不存在: {}", smbUrl);
                SMB_URL_CACHE.put(examCheckFileUrl, ""); // 缓存失败结果
                return null;
            }

            InputStream inputStream = new BufferedInputStream(new SmbFileInputStream(smbFile));
            FileUtil.writeFromStream(inputStream, localFile);
            log.info("[saveSmb] 文件下载完成: {}", filePath);

            // 5. 返回 HTTP URL
            String httpUrl = weiningApiProperties.getFileHost() + "/staticfiles/wj/" + relativePath;
            SMB_URL_CACHE.put(examCheckFileUrl, httpUrl); // 缓存成功结果
            log.info("[saveSmb] 返回HTTP URL: {}", httpUrl);
            return httpUrl;

        } catch (Exception e) {
            log.error("[saveSmb] SMB文件下载失败, smbUrl={}", smbUrl, e);
            SMB_URL_CACHE.put(examCheckFileUrl, ""); // 缓存失败结果
            return null;
        }
    }

    private String getFileTypeByUrl(String url) {
        if (StrUtil.isBlank(url)) {
            return "0";
        }

        String lowerUrl = url.toLowerCase();

        // 判断是否为图片格式
        if (lowerUrl.endsWith(".jpg") || lowerUrl.endsWith(".jpeg") ||
                lowerUrl.endsWith(".png") || lowerUrl.endsWith(".gif") ||
                lowerUrl.endsWith(".bmp") || lowerUrl.endsWith(".webp") ||
                lowerUrl.contains("image/")) {
            return "1";
        }

        // 判断是否为PDF格式
        if (lowerUrl.endsWith(".pdf") || lowerUrl.contains("application/pdf")) {
            return "2";
        }

        // 默认为未知类型
        return "0";
    }

    public KpPatientInfoDataResponse getPatientInfoRequestList(QueryPatientCodeRequest queryPatientCodeRequest) {
        KpPatientExamResultRequestParam patientExamResultRequestParam = new KpPatientExamResultRequestParam();
//        patientExamResultRequestParam.setPageSize(queryPatientCodeRequest.getPageSize());
//        patientExamResultRequestParam.setPageNum(queryPatientCodeRequest.getPageNum());
//        patientExamResultRequestParam.setStartDate(queryPatientCodeRequest.getStartTime());
//        patientExamResultRequestParam.setEndDate(queryPatientCodeRequest.getEndTime());
        patientExamResultRequestParam.setState(queryPatientCodeRequest.getState() != null ? String.valueOf(queryPatientCodeRequest.getState()) : "");
        patientExamResultRequestParam.setPatientCodes(queryPatientCodeRequest.getPatientCodes());
        try {
            String url = weiningApiProperties.getApiHost() + KpThirdConstant.API_PATIENT_EXAM_RESULT_QUERY;
            KpThirdApiResponse<KpPatientInfoDataResponse> response = httpRequestUtil.sendPostNotPrintResponseBody(url, patientExamResultRequestParam, new TypeReference<KpThirdApiResponse<KpPatientInfoDataResponse>>(){}, "查询体检人列表", weiningApiProperties.isIgnoreSslVerify());
            if (response.getCode() == 200){
                return response.getRsp();
            }else {
                log.info("查询体检人列表失败");
            }
        }catch (Exception e){
            log.info("查询体检人列表异常");
        }
        return null;
    }

    public void syncGeneralReport(String patientCode) throws Exception{
        if (StrUtil.isBlank(patientCode)) {
            log.info("体检编号为空，数据录入失败");
            return;
        }
        executeWithReportImportLock(patientCode, "同步", true,
                () -> doSyncGeneralReport(patientCode));
    }

    private void doSyncGeneralReport(String patientCode) throws Exception {
        // 根据体检编号 查询 体检人数据
        QueryPatientCodeRequest queryPatientCodeRequest = new QueryPatientCodeRequest();
//        queryPatientCodeRequest.setPageNum(1);
//        queryPatientCodeRequest.setPageSize(10);
//        queryPatientCodeRequest.setStartTime("");
//        queryPatientCodeRequest.setEndTime("");
        queryPatientCodeRequest.setState(null);
        queryPatientCodeRequest.setPatientCodes(Collections.singletonList(patientCode));
        KpPatientInfoDataResponse patientInfoDataResponse = getPatientInfoRequestList(queryPatientCodeRequest);

        if(patientInfoDataResponse == null || patientInfoDataResponse.getRows() == null){
            log.info("体软体检号查询结果为空");
            return;
        }
        for (KpPatientInfoRequest row : patientInfoDataResponse.getRows()) {
            if (StrUtil.isBlank(row.getPatientCode())) {
                log.info("体检编号为空，数据录入失败");
                continue;
            }
            if (CollUtil.isEmpty(row.getDeptInfos())){
                log.info("体检编号:{}，科室数据为空录入失败", row.getPatientCode());
                continue;
            }
            KpExaminationFormImportBO examinationFormImportBO = new KpExaminationFormImportBO();
            setPatientInfo(row, examinationFormImportBO);
            // 查询体检人员是否已存在
            Example example = new Example(KpGeneralVocaPatient.class);
            example.createCriteria().andEqualTo("patientThirdCode", examinationFormImportBO.getPatientCode());
            KpGeneralVocaPatient vocaPatient = vocapatientMapper.selectOneByExample(example);

            // 报告正在重跑或已在重跑队列（canPushReport=1 / isRunning=1），跳过同步
            if (isRerunningOrQueued(vocaPatient)) {
                log.info("体检编号[{}]正在重跑或已在重跑队列，跳过同步", vocaPatient.getPatientCode());
                continue;
            }

            if (vocaPatient != null) {
                String md5 = KpMD5Util.getMD5(JSON.toJSONString(row.getDeptInfos()));
                if (StrUtil.equals(md5, vocaPatient.getThirdReportMd5())){
                    log.info("m5值相同分科数据无变化");
                    return;
                }
                updateDepart(vocaPatient.getIdPatient(), examinationFormImportBO);
                vocaPatient.setThirdReportMd5(md5);
                vocapatientMapper.updateByPrimaryKeySelective(vocaPatient);
            }
        }
    }

    private void updateDepart(Integer idPatient, KpExaminationFormImportBO examinationFormImportBO) throws InterruptedException {

        List<KpExaminationFormDepartImportBO> hospitalDepartmentList = examinationFormImportBO.getHospitalDepartmentList();
        // 对重复科室进行收费项合并
        hospitalDepartmentList = repeatDepartMerge(hospitalDepartmentList);
        for (KpExaminationFormDepartImportBO departImportBO : hospitalDepartmentList) {
            mergePacsSingleExamFeeItems(examinationFormImportBO.getPatientCode(), departImportBO);
        }

        CountDownLatch countDownLatch = new CountDownLatch(hospitalDepartmentList.size());
        for (KpExaminationFormDepartImportBO demonstrationHospitalDepartment : hospitalDepartmentList) {
            threadPoolTaskExecutor.submit(() -> {
                try{
                    String departmentName = demonstrationHospitalDepartment.getDepartmentName();
                    // 特殊科室：空科室小结/空收费项小结用检查项结果补全
                    applySpecialDeptSummary(demonstrationHospitalDepartment);
                    String departmentSummary = demonstrationHospitalDepartment.getDepartmentSummary();

                    Example example = new Example(KpGeneralVocaPatientDepart.class);
                    example.createCriteria().andEqualTo("idPatient", idPatient)
                            .andEqualTo("departName", departmentName);
                    KpGeneralVocaPatientDepart vocaPatientDepart = vocaPatientDepartMapper.selectOneByExample(example);

                    if (vocaPatientDepart != null) {
                        vocaPatientDepart.setSummary(departmentSummary);
                        vocaPatientDepartMapper.updateByPrimaryKey(vocaPatientDepart);
                        // 开始录入收费项
                        List<KpExaminationFormFeeItemImportBO> demonstrationFeeItemList = demonstrationHospitalDepartment.getExaminationFormFeeItemImportBOList();
                        updateFeeItem(idPatient,vocaPatientDepart.getIdDepart(),demonstrationFeeItemList,demonstrationHospitalDepartment);
                    } else {
                        Set<Integer> passDepart = new HashSet<>();
                        saveSingleDepart(idPatient,passDepart,demonstrationHospitalDepartment);
                    }

                }catch (Exception e) {
                    e.printStackTrace();
                } finally {
                    countDownLatch.countDown();
                }
            });

        }
        countDownLatch.await();
    }

    private List<KpExaminationFormDepartImportBO> repeatDepartMerge(List<KpExaminationFormDepartImportBO> hospitalDepartmentList) {

        Map<String, List<KpExaminationFormDepartImportBO>> departMap = hospitalDepartmentList.stream().filter(t->StrUtil.isNotBlank(t.getDepartmentName())).collect(Collectors.groupingBy(KpExaminationFormDepartImportBO::getDepartmentName));

        return  departMap.keySet().stream().map(departmentCode -> {
            List<KpExaminationFormDepartImportBO> demonstrationHospitalDepartments = departMap.get(departmentCode);
            if (!CollUtil.isNotEmpty(demonstrationHospitalDepartments) && demonstrationHospitalDepartments.size() <= 1) {
                return demonstrationHospitalDepartments.get(0);
            }
            // 合并科室和收费项
            KpExaminationFormDepartImportBO demonstrationHospitalDepartment = demonstrationHospitalDepartments.get(0);
            for (int i = 1; i < demonstrationHospitalDepartments.size(); i++) {
                KpExaminationFormDepartImportBO demonstrationHospitalDepartmentRepeat = demonstrationHospitalDepartments.get(i);
                if (StrUtil.isNotBlank(demonstrationHospitalDepartmentRepeat.getDepartmentSummary())){
                    demonstrationHospitalDepartment.setDepartmentSummary(demonstrationHospitalDepartment.getDepartmentSummary()+"。"+demonstrationHospitalDepartmentRepeat.getDepartmentSummary());
                }
                demonstrationHospitalDepartment.getExaminationFormFeeItemImportBOList().addAll(demonstrationHospitalDepartmentRepeat.getExaminationFormFeeItemImportBOList());
            }
            return demonstrationHospitalDepartment;
        }).collect(Collectors.toList());

    }

    private void updateFeeItem(Integer idPatient, Integer departId, List<KpExaminationFormFeeItemImportBO> demonstrationFeeItemList
            , KpExaminationFormDepartImportBO demonstrationHospitalDepartment) throws InterruptedException {

        if (CollUtil.isEmpty(demonstrationFeeItemList)) {
            return;
        }

        // 查询所有收费项
        for (KpExaminationFormFeeItemImportBO demonstrationFeeItem : demonstrationFeeItemList) {

            KpGeneralDictFeeItem dictFeeItem = null;
            Example ep = new Example(KpGeneralDictFeeItem.class);
            ep.createCriteria().andEqualTo("idDepart", departId)
                    .andEqualTo("feeItemName", demonstrationFeeItem.getFeeItemName());
            KpGeneralDictFeeItem dictFeeItemOld = dictFeeItemMapper.selectOneByExample(ep);
            if (dictFeeItemOld != null) {
                dictFeeItem = dictFeeItemOld;
            } else {
                dictFeeItem = new KpGeneralDictFeeItem();
                dictFeeItem.setIsState(demonstrationFeeItem.getIsState());
                dictFeeItem.setFeeItemName(demonstrationFeeItem.getFeeItemName());
                dictFeeItem.setBriefCode(briefCodeOf(demonstrationFeeItem.getFeeItemName()));
                dictFeeItem.setIdOperate(operateId);
                dictFeeItem.setOperateName(operateName);
                dictFeeItem.setIdDepart(departId);
                dictFeeItem.setOperateTime(DateUtil8.getNowTime_EN());
                dictFeeItem.setPrice(new BigDecimal(1.0));
                dictFeeItem.setLimitDiscount("0");
                dictFeeItem.setIsConsum("0");
                // dictFeeItem.setDataType(2);
                dictFeeItem.setInterfaceCode1(demonstrationFeeItem.getFeeItemCode());
                dictFeeItemMapper.insertSelective(dictFeeItem);
                // 查询字典收费项
                Example example1 = new Example(KpGeneralDictFeeItem.class);
                example1.createCriteria().andEqualTo("idDepart",departId)
                        .andEqualTo("feeItemName", demonstrationFeeItem.getFeeItemName());
                KpGeneralDictFeeItem dictFeeItemNew = dictFeeItemMapper.selectOneByExample(example1);
                dictFeeItem = dictFeeItemNew;
            }
            //查询收费项
            Example example = new Example(KpGeneralVocaPatientFeeItem.class);
            example.createCriteria().andEqualTo("idPatient",idPatient)
                    .andEqualTo("idDepart", departId)
                    .andEqualTo("feeItemName", demonstrationFeeItem.getFeeItemName());
            KpGeneralVocaPatientFeeItem vocaPatientFeeItem = vocaPatientFeeItemMapper.selectOneByExample(example);
            if (vocaPatientFeeItem != null) {
                //更新
                updateExamItem(idPatient,dictFeeItem,demonstrationFeeItem.getExaminationItemList(),demonstrationHospitalDepartment,vocaPatientFeeItem);
            } else {
                addFeeItem(idPatient, dictFeeItem,demonstrationHospitalDepartment,demonstrationFeeItem);
            }
        }
    }

    private void addFeeItem(Integer idPatient, KpGeneralDictFeeItem dictFeeItem
            , KpExaminationFormDepartImportBO demonstrationHospitalDepartment
            , KpExaminationFormFeeItemImportBO examinationFormFeeItemImportBO) {
        List<KpExaminationFormItemImportBO> examinationItemList = examinationFormFeeItemImportBO.getExaminationItemList();

        KpGeneralVocaPatientFeeItem vocaPatientFeeItem = new KpGeneralVocaPatientFeeItem();
        vocaPatientFeeItem.setIdPatient(idPatient);
        vocaPatientFeeItem.setIdFeeItem(dictFeeItem.getIdFeeItem());
        vocaPatientFeeItem.setFeeItemName(dictFeeItem.getFeeItemName());
        vocaPatientFeeItem.setPrice(dictFeeItem.getPrice());
        vocaPatientFeeItem.setFactprice(dictFeeItem.getPrice());
        vocaPatientFeeItem.setIsSuitType("3");
        vocaPatientFeeItem.setIsFeeType("0");
        vocaPatientFeeItem.setIsDataFrom("0");
        vocaPatientFeeItem.setIsRegister("1");
        vocaPatientFeeItem.setIsFeeState("1");
        vocaPatientFeeItem.setOperateTime(DateUtil8.getNowTime_EN());
        vocaPatientFeeItem.setExamineName(examinationFormFeeItemImportBO.getCheckDoctorName());
        vocaPatientFeeItem.setExamineTime(examinationFormFeeItemImportBO.getCheckDate());
        vocaPatientFeeItem.setCheckDoctorNamePic(examinationFormFeeItemImportBO.getCheckDoctorNamePic());
        vocaPatientFeeItem.setReviewDoctorName(examinationFormFeeItemImportBO.getReviewDoctorName());
        vocaPatientFeeItem.setReviewDoctorNamePic(examinationFormFeeItemImportBO.getReviewDoctorNamePic());
        if ("0".equals(examinationFormFeeItemImportBO.getIsState())) {
            vocaPatientFeeItem.setIsExamine("2");
        } else {
            vocaPatientFeeItem.setIsExamine("1");
        }
        vocaPatientFeeItem.setIsConsum("0");
        if (CollUtil.isNotEmpty(examinationItemList)) {
            vocaPatientFeeItem.setExamineName(examinationItemList.get(0).getExamItemOperateName());
            vocaPatientFeeItem.setExamineTime(examinationItemList.get(0).getExamItemOperateTime());
        }
        vocaPatientFeeItem.setIdDepart(dictFeeItem.getIdDepart());
        vocaPatientFeeItem.setThirdFeeCode(examinationFormFeeItemImportBO.getFeeItemCode());
        vocaPatientFeeItem.setSummary(examinationFormFeeItemImportBO.getSummary());
        vocaPatientFeeItemMapper.insertSelective(vocaPatientFeeItem);
        //检查项
        updateExamItem(idPatient, dictFeeItem, examinationItemList
                ,demonstrationHospitalDepartment,vocaPatientFeeItem);
    }

    private void updateExamItem(Integer idPatient, KpGeneralDictFeeItem dictfeeitem, List<KpExaminationFormItemImportBO> examinationItemList, KpExaminationFormDepartImportBO demonstrationHospitalDepartment,KpGeneralVocaPatientFeeItem vocaPatientFeeItem) {

        if (CollUtil.isEmpty(examinationItemList)) {
            return;
        }

        // 查询业务收费项id
        Example example_vpfi = new Example(KpGeneralVocaPatientFeeItem.class);
        example_vpfi.createCriteria().andEqualTo("idPatient", idPatient)
                .andEqualTo("feeItemName", dictfeeitem.getFeeItemName());
        List<KpGeneralVocaPatientFeeItem> vocapatientfeeitems = vocaPatientFeeItemMapper.selectByExample(example_vpfi);
        for (KpExaminationFormItemImportBO examinationItem : examinationItemList) {
            // 保存检查项
            List<KpGeneralDictExamItem> dictexamitems = dictExamItemMapper.selectByDeptAndFeeAndExam(
                    dictfeeitem.getIdDepart(), dictfeeitem.getIdFeeItem(), examinationItem.getItemName());
            if (dictexamitems.size() == 0) {
                log.info("检查项信息不存在: {}，尝试插入字典检查信息", examinationItem.getItemName());
                KpGeneralDictExamItem dictExamItem = new KpGeneralDictExamItem();
                dictExamItem.setExamItemName(examinationItem.getItemName());
                dictExamItem.setBriefCode(briefCodeOf(examinationItem.getItemName()));
                dictExamItem.setIsState("1");
                dictExamItem.setIdOperate(operateId);
                dictExamItem.setOperateName(operateName);
                dictExamItem.setOperateTime(DateUtil8.getNowTime_EN());
                dictExamItem.setIdDepart(dictfeeitem.getIdDepart());
                dictExamItem.setInterfaceCode1(examinationItem.getItemCode());
                // dictExamItem.setDataType(2);
                // 检查项类型判断 这里如果检查项的值为纯数字那么设置为计算型检查项，否则设置为录入型检查项
                // 1为录入型 2为计算型结果 3 为体征型结果
                if (NumberUtil.isNumber(examinationItem.getExamItemValue())) {
                    dictExamItem.setValuetype("2");
                } else {
                    dictExamItem.setValuetype("1");
                }
                int insertedExamItemCount = dictExamItemMapper.insertSelective(dictExamItem);
                if (insertedExamItemCount != 1 || dictExamItem.getIdExamItem() == null) {
                    throw new MyBusinessException(-1, "检查项字典新增失败或未返回主键：" + dictExamItem.getExamItemName());
                }
                // 使用本次插入返回的主键，避免同科室同名旧项抢占收费映射。
                dictexamitems = Collections.singletonList(dictExamItem);

                Example example2 = new Example(KpDictFeeExam.class);
                example2.createCriteria().andEqualTo("idFeeItem", dictfeeitem.getIdFeeItem())
                        .andEqualTo("idExamItem", dictexamitems.get(0).getIdExamItem());
                KpDictFeeExam dictfeeExam1 = dictFeeExamMapper.selectOneByExample(example2);
                if (dictfeeExam1 == null) {
                    // 插入检查项、收费项关联表
                    KpDictFeeExam dictfeeExam = new KpDictFeeExam();
                    dictfeeExam.setIdFeeItem(dictfeeitem.getIdFeeItem());
                    dictfeeExam.setIdExamItem(dictexamitems.get(0).getIdExamItem());
                    dictfeeExam.setOperateTime(DateUtil8.getNowTime_EN());
                    dictfeeExam.setIdOperate(operateId);
                    dictfeeExam.setOperateName(operateName);
                    dictFeeExamMapper.insertSelective(dictfeeExam);
                }
            }
            KpGeneralDictExamItem dictexamitem = dictexamitems.get(0);

            KpGeneralVocaPatientExamItem vocaPatientExamItem = null;
            try {
                Example example3 = new Example(KpGeneralVocaPatientExamItem.class);
                example3.createCriteria().andEqualTo("idPatient", idPatient)
                        .andEqualTo("idExamItem", dictexamitem.getIdExamItem())
                        .andEqualTo("idPatientFeeItem",vocaPatientFeeItem.getIdPatientFeeItem());
                List<KpGeneralVocaPatientExamItem> vocaPatientExamItems = vocaPatientExamItemMapper.selectByExample(example3);
                if (CollUtil.isNotEmpty(vocaPatientExamItems)) {
                    // 删除多余检查项
                    for (int i = 1; i < vocaPatientExamItems.size(); i++) {
                        KpGeneralVocaPatientExamItem item = vocaPatientExamItems.get(i);
                        int delete = vocaPatientExamItemMapper.deleteByPrimaryKey(item.getIdPatientExamItem());
                        log.info("删除多余检查项: {},删除结果: {}", item.getIdPatientExamItem(), delete);
                    }
                    vocaPatientExamItem = vocaPatientExamItems.get(0);
                }
            } catch (Exception e) {
                e.printStackTrace();
                log.error("idPatient:{},idExamItem:{},idPatientFeeItem:{}",idPatient,dictexamitem.getIdExamItem(),vocaPatientFeeItem.getIdPatientFeeItem());
                continue;
            }
            if (vocaPatientExamItem != null) {
                //更新
                vocaPatientExamItem.setExamItemName(examinationItem.getItemName());
                vocaPatientExamItem.setFeeItemName(dictfeeitem.getFeeItemName());
                vocaPatientExamItem.setRangeValue(examinationItem.getRangeValue());
                vocaPatientExamItem.setUnit(examinationItem.getUnit());
                vocaPatientExamItem.setExamItemValue(examinationItem.getExamItemValue());
                vocaPatientExamItem.setDiagnosticResult(examinationItem.getExamItemSummary());
                vocaPatientExamItem.setOperateTime(DateUtil8.getNowTime_EN());
                vocaPatientExamItem.setThirdItemCode(examinationItem.getRptItemCode());
                vocaPatientExamItem.setCheckDoctorNamePic(examinationItem.getCheckDoctorNamePic());
                vocaPatientExamItem.setCheckDoctorName(examinationItem.getCheckDoctorName());
                vocaPatientExamItem.setCheckDate(examinationItem.getCheckDate());
                vocaPatientExamItem.setReviewDoctorNamePic(examinationItem.getReviewDoctorNamePic());
                vocaPatientExamItem.setReviewDoctorName(examinationItem.getReviewDoctorName());
                vocaPatientExamItem.setCheckGroupName(examinationItem.getCheckGroupName());
                vocaPatientExamItem.setImageNumber(examinationItem.getImageNumber());
                vocaPatientExamItem.setCheckNumber(examinationItem.getCheckNumber());
                if (StrUtil.isNotBlank(examinationItem.getItemAbnormalFlag())) {
                    vocaPatientExamItem.setLisTag(examinationItem.getItemAbnormalFlag());
                    vocaPatientExamItem.setIdSevereLevel(3);
                }
                if (CollUtil.isNotEmpty(vocapatientfeeitems)) {
                    vocaPatientExamItem.setIdPatientFeeItem(vocapatientfeeitems.get(0).getIdPatientFeeItem());
                }
                int i = vocaPatientExamItemMapper.updateByPrimaryKey(vocaPatientExamItem);
                log.info("检查项信息更新成功: {},更新结果: {}", vocaPatientExamItem.getExamItemName(), i);
            } else {
                //新增
                vocaPatientExamItem = new KpGeneralVocaPatientExamItem();
                vocaPatientExamItem.setIdPatient(idPatient);
                vocaPatientExamItem.setIdExamItem(dictexamitem.getIdExamItem());
                vocaPatientExamItem.setIdDepart(dictexamitem.getIdDepart());
                vocaPatientExamItem.setOperateTime(DateUtil8.getNowTime_EN());
                vocaPatientExamItem.setExamItemName(examinationItem.getItemName());
                vocaPatientExamItem.setExamItemValue(examinationItem.getExamItemValue());
                vocaPatientExamItem.setDiagnosticResult(examinationItem.getExamItemSummary());
                vocaPatientExamItem.setNote(examinationItem.getExamItemNote());
                vocaPatientExamItem.setInterfaceCode1(examinationItem.getItemCode());
                vocaPatientExamItem.setFeeItemName(dictfeeitem.getFeeItemName());
                vocaPatientExamItem.setRangeValue(examinationItem.getRangeValue());
                vocaPatientExamItem.setUnit(examinationItem.getUnit());
                vocaPatientExamItem.setThirdItemCode(examinationItem.getRptItemCode());
                vocaPatientExamItem.setCheckDoctorNamePic(examinationItem.getCheckDoctorNamePic());
                vocaPatientExamItem.setCheckDoctorName(examinationItem.getCheckDoctorName());
                vocaPatientExamItem.setCheckDate(examinationItem.getCheckDate());
                vocaPatientExamItem.setReviewDoctorNamePic(examinationItem.getReviewDoctorNamePic());
                vocaPatientExamItem.setReviewDoctorName(examinationItem.getReviewDoctorName());
                vocaPatientExamItem.setCheckGroupName(examinationItem.getCheckGroupName());
                vocaPatientExamItem.setImageNumber(examinationItem.getImageNumber());
                vocaPatientExamItem.setCheckNumber(examinationItem.getCheckNumber());
                if (StrUtil.isNotBlank(examinationItem.getItemAbnormalFlag())) {
                    vocaPatientExamItem.setLisTag(examinationItem.getItemAbnormalFlag());
                    vocaPatientExamItem.setIdSevereLevel(3);
                }

                if (CollUtil.isNotEmpty(vocapatientfeeitems)) {
                    vocaPatientExamItem.setIdPatientFeeItem(vocapatientfeeitems.get(0).getIdPatientFeeItem());
                }
                int i = vocaPatientExamItemMapper.insertSelective(vocaPatientExamItem);
                log.info("检查项信息录入成功: {},录入结果: {}", vocaPatientExamItem.getExamItemName(), i);
            }

            // 如果属于pacs科室
            Example example1 = new Example(KpVocaPatientExamItemSign.class);
            example1.createCriteria().andEqualTo("idPatientExamItem",vocaPatientExamItem.getIdPatientExamItem());
            KpVocaPatientExamItemSign vocapatientexamitemsign = vocaPatientExamItemSignMapper.selectOneByExample(example1);
            if (vocapatientexamitemsign == null && "PACS".equalsIgnoreCase(demonstrationHospitalDepartment.getDepartmentType())) {
                vocapatientexamitemsign = new KpVocaPatientExamItemSign();
                vocapatientexamitemsign.setIdPatient(idPatient);
                vocapatientexamitemsign.setIdPatientExamItem(vocaPatientExamItem.getIdPatientExamItem());
                vocapatientexamitemsign.setExamItemSignName(examinationItem.getItemName());
                vocapatientexamitemsign.setSignValue(examinationItem.getItemImageDesc());
                vocapatientexamitemsign.setIdSevereLevel(0);
                vocapatientexamitemsign.setOperateTime(DateUtil8.getNowTime_EN());
                int i1 = vocaPatientExamItemSignMapper.insertSelective(vocapatientexamitemsign);
                log.info("pacs检查项签名信息录入成功: {}", i1);
            } else if (vocapatientexamitemsign != null && "PACS".equalsIgnoreCase(demonstrationHospitalDepartment.getDepartmentType())) {
                //更新
                vocapatientexamitemsign.setExamItemSignName(examinationItem.getItemName());
                vocapatientexamitemsign.setSignValue(examinationItem.getItemImageDesc());
                vocapatientexamitemsign.setOperateTime(DateUtil8.getNowTime_EN());
                int i1 = vocaPatientExamItemSignMapper.updateByPrimaryKeySelective(vocapatientexamitemsign);
                log.info("pacs检查项签名信息更新成功: {},更新结果: {}", vocapatientexamitemsign.getExamItemSignName(), i1);
            }
        }
    }

    private boolean saveSingleDepart(Integer idPatient, Set<Integer> passDepart, KpExaminationFormDepartImportBO demonstrationHospitalDepartment) throws InterruptedException {
        String departmentName = demonstrationHospitalDepartment.getDepartmentName();
        // 特殊科室：空科室小结/空收费项小结用检查项结果补全（并回写 BO，供后续 saveFeeItem 使用）
        applySpecialDeptSummary(demonstrationHospitalDepartment);
        String departmentSummary = demonstrationHospitalDepartment.getDepartmentSummary();

        // 找到合适的科室
        Example example = new Example(KpGeneralDictDepart.class);
        example.createCriteria().andEqualTo("departName", departmentName);
        KpGeneralDictDepart dictDepartOld = dictdepartMapper.selectOneByExample(example);

        if (dictDepartOld == null) {
            log.error("科室关联信息不存在: {},开始新增", departmentName);
            // 新增科室
            KpGeneralDictDepart dictdepart = new KpGeneralDictDepart();
            dictdepart.setIsState("1");
            dictdepart.setDepartType(demonstrationHospitalDepartment.getDepartmentType());
            dictdepart.setDepartName(departmentName);
            dictdepart.setBriefCode(Py.codeOf(dictdepart.getDepartName()));
            dictdepart.setIdOperate(operateId);
            dictdepart.setOperateName(operateName);
            dictdepart.setOperateTime(DateUtil8.getNowTime_EN());
            dictdepart.setIsShow(1);
            // dictdepart.setDataType(2);
            dictdepart.setThirdIdDepart(demonstrationHospitalDepartment.getDepartmentCode());
            dictdepartMapper.insertSelective(dictdepart);
            log.info("科室新增成功: {}", departmentName);

        }

        // 系统科室信息
        Example example1 = new Example(KpGeneralDictDepart.class);
        example1.createCriteria().andEqualTo("departName", departmentName);
        KpGeneralDictDepart dictdepart = dictdepartMapper.selectOneByExample(example1);
        passDepart.add(dictdepart.getIdDepart());

        // 保存业务科室信息（使用特殊处理后的 departmentSummary，避免只改局部变量未落库）
        KpGeneralVocaPatientDepart vocapatientdepart = new KpGeneralVocaPatientDepart();
        vocapatientdepart.setIdPatient(idPatient);
        vocapatientdepart.setIdDepart(dictdepart.getIdDepart());
        vocapatientdepart.setIsState("1");
        vocapatientdepart.setDepartName(dictdepart.getDepartName());
        vocapatientdepart.setSummary(departmentSummary);
        vocapatientdepart.setSummaryTime(demonstrationHospitalDepartment.getDepartmentSummaryTime());
        vocapatientdepart.setOperateTime(DateUtil8.getNowTime_EN());
        vocapatientdepart.setIdOperate(operateId);
        vocapatientdepart.setOperateName(operateName);
        vocapatientdepart.setThirdIdDepart(demonstrationHospitalDepartment.getDepartmentCode());
        int departInsert = vocaPatientDepartMapper.insertSelective(vocapatientdepart);

        if (departInsert != 1) {
            log.error("科室信息录入失败: {}", departmentName);
            return true;
        }

        // 开始录入收费项
        List<KpExaminationFormFeeItemImportBO> demonstrationFeeItemList = demonstrationHospitalDepartment.getExaminationFormFeeItemImportBOList();
        saveFeeItem(idPatient,dictdepart.getIdDepart(),demonstrationFeeItemList, demonstrationHospitalDepartment);
        return false;
    }

    @FunctionalInterface
    private interface ReportImportAction<E extends Exception> {
        void execute() throws E;
    }
}
