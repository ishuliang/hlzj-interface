package com.hjk.init.hems.hemsinterface.service.zhongke.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.TypeReference;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.hjk.init.hems.hemsinterface.domain.bo.*;
import com.hjk.init.hems.hemsinterface.domain.bo.zhongke.*;
import com.hjk.init.hems.hemsinterface.domain.dto.common.CancelInspectionDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.common.RejectInitialInspectionDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.common.ReportPushDTO;
import com.hjk.init.hems.hemsinterface.domain.tr.*;
import com.hjk.init.hems.hemsinterface.domain.vo.RejectInspectionRequestVO;
import com.hjk.init.hems.hemsinterface.exceptions.MyBusinessException;
import com.hjk.init.hems.hemsinterface.mapper.tr.*;
import com.hjk.init.hems.hemsinterface.service.zhongke.DictDataService;
import com.hjk.init.hems.hemsinterface.service.zhongke.ReportDataService;
import com.hjk.init.hems.hemsinterface.util.HttpRequestUtil;
import com.hjk.init.hems.hemsinterface.util.MD5Util;
import com.hjk.init.hems.hemsinterface.util.RedisUtil;
import com.hjk.init.hems.hemsinterface.util.ThreadLocalUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author zlp
 * @description
 * @since 2026/2/28
 */
@Slf4j
@Service("zhongkeReportDataService")
public class ReportDataServiceImpl implements ReportDataService {
    @Resource
    private VocapatientconclusionMapper vocapatientconclusionMapper;
    @Resource
    private DictUserMapper dictUserMapper;
    @Resource
    private VocapatientMapper vocapatientMapper;
    @Resource
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private DictExamItemMapper dictExamItemMapper;
    @Resource
    private VocaPatientDepartMapper vocaPatientDepartMapper;
    @Resource
    private VocaPatientExamItemMapper vocaPatientExamItemMapper;
    @Resource
    private VocaPatientFeeItemMapper vocaPatientFeeItemMapper;
    @Resource
    private VocaPatientExtendMapper vocaPatientExtendMapper;
    @Resource
    private DictDepartMapper dictdepartMapper;
    @Resource
    private DictFeeItemMapper dictFeeItemMapper;
    @Resource
    private DictFeeExamMapper dictFeeExamMapper;

    @Resource
    private VocaPatientExamItemPictureMapper vocaPatientExamItemPictureMapper;
    @Resource
    private VocaPatientExamItemSignMapper vocaPatientExamItemSignMapper;
    @Resource
    private VocaPatientExamItemPictureConvertMapper vocaPatientExamItemPictureConvertMapper;
    @Resource
    private RedisUtil redisUtil;
    @Resource
    private SysCodeTypeMapper sysCodeTypeMapper;
    @Resource
    private DictConclusionMapper dictConclusionMapper;
    @Resource
    private CalendarDataSyncRecordMapper calendarDataSyncRecordMapper;
    @Resource
    private PrintTemplateConfigMapper printTemplateConfigMapper;
    @Resource
    private DictDataService dictDataService;
    @Resource
    private HttpRequestUtil httpRequestUtil;
    @Resource
    private ZhongkeApiProperties zhongkeApiProperties;

    // 操作人信息
    Integer operateId = -2;

    @Value("${hospital.operateName:主检系统}")
    String operateName;


    /**
     * redis init item
     */
    private static final String VERIFY_ITEM = "verify_report";
    /**
     * 过期时间
     */
    private static final Integer EXPIRE_TIME = 60 * 60 * 24 * 30 * 3;
    /**
     * 文件名
     */
    private static final String SYNC_CAL_DATA_FILENAME = "/app/shundelogs/syncCalendarDataRecord.json";
    /**
     * 固定角色id 默认医生
     */
    private static final Integer ROLE_ID = 10;
    /**
     * 默认密码 111111
     */
    private static final String defaultPassword = "111111";
    private static final String localDir = "/usr/local/helianHome/staticfiles";

    /**
     * 推送接口读取超时时间（毫秒）
     */
    private static final int PUSH_READ_TIMEOUT = 20000;
    /**
     * 推送接口最大尝试次数（含首次调用）
     */
    private static final int PUSH_MAX_ATTEMPTS = 3;
    /**
     * 推送接口失败重试间隔（毫秒）
     */
    private static final long PUSH_RETRY_INTERVAL_MS = 2000L;
    /**
     * 推送锁key前缀
     */
    private static final String PUSH_LOCK_KEY_PREFIX = "zhongke:push_conclusion:lock:";
    /**
     * 推送锁有效期（秒），需大于单次推送最大耗时
     * （3次×（5s连接+20s读取）+ 2次×2s重试等待 ≈ 79s）
     */
    private static final int PUSH_LOCK_EXPIRE_SECONDS = 120;
    /**
     * 等待获取推送锁的超时时间（毫秒）
     */
    private static final long PUSH_LOCK_WAIT_TIMEOUT_MS = 120 * 1000;
    /**
     * 获取推送锁失败后的重试间隔（毫秒）
     */
    private static final long PUSH_LOCK_RETRY_INTERVAL_MS = 200;
    /**
     * 异常分类-其他异常（HEMS 内 abnormaltype 的一种取值）
     */
    private static final String ABNORMAL_TYPE_OTHER = "其他异常";
    /**
     * 异常分类-C类，三方要求“其他异常”按 C 类上报
     */
    private static final String DISEASE_TYPE_C = "C类";

    private static final Map<Integer, String> numStrMap = ImmutableMap.<Integer, String>builder()
            .put(1, "一、")
            .put(2, "二、")
            .put(3, "三、").build();


    @Override
    public ApiResponse rejectInitialInspection(RejectInitialInspectionDTO requestVO) {
        try {
            VocaPatient vocaPatient = vocapatientMapper.selectByPrimaryKey(requestVO.getIdPatient());
            if (vocaPatient == null){
                return ApiResponse.fail("体检人不存在: " + requestVO.getIdPatient());
            }
            PatientAuditInfo patientAuditInfo = new PatientAuditInfo();
            AuditDetail auditDetail = new AuditDetail();

            patientAuditInfo.setPatientCode(vocaPatient.getPatientCode());
            patientAuditInfo.setStatus("1");
            patientAuditInfo.setAuditInfo(auditDetail);
            List<RejectInfo> list = Lists.newArrayList();
            RejectInfo rejectInfo = new RejectInfo();
            DictUser dictUser = dictUserMapper.selectByPrimaryKey(requestVO.getOperateId());
            if (dictUser == null){
                return ApiResponse.fail("操作医生信息不存在: " + requestVO.getOperateId());
            }
            rejectInfo.setRejectOperateId(dictUser.getThirdIdUser());
            rejectInfo.setRejectTime(DateUtil.now());
            rejectInfo.setRejectReson(requestVO.getRefuseReason());
            list.add(rejectInfo);
            auditDetail.setRejectInfos(list);

            ThreadLocalUtil.setMsg(vocaPatient.getPatientCode());
            String url = zhongkeApiProperties.getApiHost() + ThirdConstant.API_INITIAL_INSPECTION_REJECT;
            ThirdApiResponse<String> response = httpRequestUtil.sendPost(url, patientAuditInfo, new TypeReference<ThirdApiResponse<String>>(){}, "打回初审", zhongkeApiProperties.isIgnoreSslVerify());
            if (response.getCode() == 200){
                return ApiResponse.ok("打回初审成功");
            }else {
                return ApiResponse.fail("打回初审失败: " + response.getMessage());
            }
        }catch (Exception e){
            log.error("打回初审异常", e);
            return ApiResponse.fail("打回初审异常");
        }
    }

    @Override
    public ApiResponse cancelFirstInspection(CancelInspectionDTO dto) {
        try {
            VocaPatient vocaPatient = vocapatientMapper.selectByPrimaryKey(dto.getIdPatient());
            if (vocaPatient == null){
                return ApiResponse.fail("体检人不存在: " + dto.getIdPatient());
            }
            PatientAuditInfo patientAuditInfo = new PatientAuditInfo();
            AuditDetail auditDetail = new AuditDetail();

            patientAuditInfo.setPatientCode(vocaPatient.getPatientCode());
            patientAuditInfo.setStatus("3");
            patientAuditInfo.setAuditInfo(auditDetail);
            List<RejectInfo> list = Lists.newArrayList();
            RejectInfo rejectInfo = new RejectInfo();
            DictUser dictUser = dictUserMapper.selectByPrimaryKey(dto.getOperateId());
            if (dictUser == null){
                return ApiResponse.fail("操作医生信息不存在: " + dto.getOperateId());
            }
            rejectInfo.setRejectOperateId(dictUser.getThirdIdUser());
            rejectInfo.setRejectTime(DateUtil.now());
            rejectInfo.setRejectReson(dto.getRefuseReason());
            list.add(rejectInfo);
            auditDetail.setRejectInfos(list);
            ThreadLocalUtil.setMsg(vocaPatient.getPatientCode());
            String url = zhongkeApiProperties.getApiHost() + ThirdConstant.API_INITIAL_INSPECTION_CANCEL;
            ThirdApiResponse<String> response = httpRequestUtil.sendPost(url, patientAuditInfo, new TypeReference<ThirdApiResponse<String>>(){}, "取消初检", zhongkeApiProperties.isIgnoreSslVerify());
            if (response.getCode() == 200){
                return ApiResponse.ok("取消初检成功");
            }else {
                return ApiResponse.fail("取消初检失败: " + response.getMessage());
            }
        }catch (Exception e){
            log.error("取消初检异常", e);
            return ApiResponse.fail("取消初检异常");
        }
    }

    @Override
    public ApiResponse cancelFinalInspection(CancelInspectionDTO dto) {
        try {
            VocaPatient vocaPatient = vocapatientMapper.selectByPrimaryKey(dto.getIdPatient());
            if (vocaPatient == null){
                return ApiResponse.fail("体检人不存在: " + dto.getIdPatient());
            }
            PatientAuditInfo patientAuditInfo = new PatientAuditInfo();
            AuditDetail auditDetail = new AuditDetail();

            patientAuditInfo.setPatientCode(vocaPatient.getPatientCode());
            patientAuditInfo.setStatus("4");
            patientAuditInfo.setAuditInfo(auditDetail);
            List<RejectInfo> list = Lists.newArrayList();
            RejectInfo rejectInfo = new RejectInfo();
            DictUser dictUser = dictUserMapper.selectByPrimaryKey(dto.getOperateId());
            if (dictUser == null){
                return ApiResponse.fail("操作医生信息不存在: " + dto.getOperateId());
            }
            rejectInfo.setRejectOperateId(dictUser.getThirdIdUser());
            rejectInfo.setRejectTime(DateUtil.now());
            rejectInfo.setRejectReson(dto.getRefuseReason());
            list.add(rejectInfo);
            DictUser firstDoctor = dictUserMapper.selectByPrimaryKey(vocaPatient.getIdFinalExam());
            if (firstDoctor == null){
                return ApiResponse.fail("初检医生信息不存在: " + vocaPatient.getIdFinalExam());
            }
            auditDetail.setFirstCheckOperateId(firstDoctor.getThirdIdUser());
            auditDetail.setFirstCheckOperateTime(DateUtil.now());
            auditDetail.setRejectInfos(list);

            ThreadLocalUtil.setMsg(vocaPatient.getPatientCode());
            String url = zhongkeApiProperties.getApiHost() + ThirdConstant.API_FINAL_INSPECTION_CANCEL;
            ThirdApiResponse<String> response = httpRequestUtil.sendPost(url, patientAuditInfo, new TypeReference<ThirdApiResponse<String>>(){}, "取消终检", zhongkeApiProperties.isIgnoreSslVerify());
            if (response.getCode() == 200){
                return ApiResponse.ok("取消终检成功");
            }else {
                return ApiResponse.fail("取消终检失败: " + response.getMessage());
            }
        }catch (Exception e){
            log.error("取消终检异常", e);
            return ApiResponse.fail("取消终检异常");
        }
    }

    @Override
    public ApiResponse pushInitialReport(ReportPushDTO dto) {
        ThreadLocalUtil.setMsg(dto.getPatientCode());
        if (dto.getIdPatient() == null) {
            return ApiResponse.fail("idPatient为空");
        }
        /*VocaPatient vocaPatient = vocapatientMapper.selectByPrimaryKey(idPatient);
        if (vocaPatient == null) {
            return ApiResponse.fail("未找到体检人信息");
        }*/
        List<ConclusionAndSuggestParam> conclusionAndSuggestList = Lists.newArrayList();
        List<DiseaseInfoParam> diseaseInfoList = Lists.newArrayList();
        ReportPushParam reportPushParam = new ReportPushParam();
        reportPushParam.setConclusionAndSuggest(conclusionAndSuggestList);
        reportPushParam.setDiseaseInfo(diseaseInfoList);
        reportPushParam.setPatientCode(dto.getPatientCode());

        String firstInspectionDoctorCode = dto.getFinalExamCode();
        if (org.apache.commons.lang3.StringUtils.isBlank(firstInspectionDoctorCode)) {
            throw new MyBusinessException(-1, "初检人员code为空");
        }
        reportPushParam.setFirstInspectionDoctorId(firstInspectionDoctorCode);
        String firstExamTime = org.apache.commons.lang3.StringUtils.isNotBlank(dto.getFinalExamTime())
                ? dto.getFinalExamTime()
                : DateUtil.now();
        reportPushParam.setFirstInspectionTime(firstExamTime);
        reportPushParam.setFirstInspectionDoctorName(dto.getFinalExamName());
        setConclusion(reportPushParam, dto);
        reportPushParam.setState("2");
        try {
            String url = zhongkeApiProperties.getApiHost() + ThirdConstant.API_SYNC_GENERAL_CONCLUSIONS;
            ThirdApiResponse<String> response = pushConclusionWithRetry(url, reportPushParam, "主检推送");
            if (response.getCode() == 200){
                return ApiResponse.ok("主检推送成功");
            }else {
                return ApiResponse.fail("主检推送失败: " + response.getMessage());
            }
        }catch (Exception e){
            return ApiResponse.fail("主检推送异常");
        }finally {
            ThreadLocalUtil.removeMsg();
        }
    }

    private void setConclusion(ReportPushParam reportPushParam, ReportPushDTO dto) {
        Map<Integer, DictDepart> departMap = dictdepartMapper.selectAll().stream().collect(Collectors.toMap(DictDepart::getIdDepart, Function.identity()));

        Example example = new Example(Vocapatientconclusion.class);
        example.createCriteria().andEqualTo("idPatient", dto.getIdPatient())
                .andEqualTo("isState","1")
                .andIn("isMerge", Lists.newArrayList(0, 1))// 被合并结论不推送
                .andEqualTo("deleted",0);
        List<Vocapatientconclusion> vocapatientconclusionList = vocapatientconclusionMapper.selectByExample(example);
        List<ConclusionAndSuggestParam> conclusionAndSuggestList = Lists.newArrayList();
        List<DiseaseInfoParam> diseaseInfoList = Lists.newArrayList();
        vocapatientconclusionList.sort(Comparator.comparing(
                t -> {
                    String displayOrder = t.getDisplayOrder();
                    if (displayOrder == null) {
                        return Integer.MAX_VALUE; // null值放到最后
                    }
                    try {
                        return Integer.parseInt(displayOrder);
                    } catch (NumberFormatException e) {
                        return Integer.MAX_VALUE; // 无法解析为数字的放到最后
                    }
                }
        ));

        // 传结论
        List<String> diseaseTypes = Lists.newArrayList("A类","B类","C类");
        int i=0;
        for (Vocapatientconclusion vocapatientconclusion : vocapatientconclusionList) {
            Example example1 = new Example(DictConclusion.class);
            example1.createCriteria().andEqualTo("conclusionName", vocapatientconclusion.getConclusionName());
            // List<DictConclusion> dictConclusions = dictConclusionMapper.selectByExample(example1);

            ConclusionAndSuggestParam conclusionAndSuggest = new ConclusionAndSuggestParam();
            conclusionAndSuggest.setConclusionName(vocapatientconclusion.getConclusionName());
            conclusionAndSuggest.setSuggest(vocapatientconclusion.getSuggest());
            conclusionAndSuggest.setDiseaseExplain(vocapatientconclusion.getAnalysis());
            conclusionAndSuggest.setConclusionOrder(vocapatientconclusion.getDisplayOrder());
            conclusionAndSuggest.setDiseaseType(convertDiseaseType(vocapatientconclusion.getAbnormaltype()));
            conclusionAndSuggest.setConclusionBasis(vocapatientconclusion.getConclusionBasis());
            i++;
            conclusionAndSuggest.setPatientConclusionId(String.valueOf(vocapatientconclusion.getIdPatientconclusion()));
            if (vocapatientconclusion.getIsMerge() != null){
                conclusionAndSuggest.setIsMerge(vocapatientconclusion.getIsMerge());
            }
            if(vocapatientconclusion.getIDPatientConclusionMerge() != null){
                conclusionAndSuggest.setPPatientConclusionId(vocapatientconclusion.getIDPatientConclusionMerge());
            }


            DictDepart dictDepart = departMap.getOrDefault(vocapatientconclusion.getIdDepart(), new DictDepart());
            conclusionAndSuggest.setDeptCode(dictDepart.getThirdIdDepart());
            conclusionAndSuggestList.add(conclusionAndSuggest);

            DiseaseInfoParam diseaseInfo = new DiseaseInfoParam();
            diseaseInfo.setDiseaseName(vocapatientconclusion.getConclusionName());
            diseaseInfo.setDiseaseExplain(vocapatientconclusion.getAnalysis());
            diseaseInfo.setDiseaseOrder(StrUtil.isBlank(vocapatientconclusion.getDisplayOrder()) ? "9999" : vocapatientconclusion.getDisplayOrder());
            diseaseInfo.setPatientConclusionId(String.valueOf(vocapatientconclusion.getIdPatientconclusion()));
            if (vocapatientconclusion.getIsMerge() != null){
                diseaseInfo.setIsMerge(String.valueOf(vocapatientconclusion.getIsMerge()));
            }
            if(vocapatientconclusion.getIDPatientConclusionMerge() != null){
                diseaseInfo.setPPatientConclusionId(String.valueOf(vocapatientconclusion.getIDPatientConclusionMerge()));
            }

            diseaseInfoList.add(diseaseInfo);
        }
        StringBuilder summary = new StringBuilder();
        Example vpdExample = new Example(VocaPatientDepart.class);
        vpdExample.createCriteria().andEqualTo("idPatient", dto.getIdPatient());
        List<VocaPatientDepart> vocaPatientDeparts = vocaPatientDepartMapper.selectByExample(vpdExample);
        for (VocaPatientDepart vocaPatientDepart : vocaPatientDeparts) {
            if (StrUtil.isNotBlank(vocaPatientDepart.getSummary())){
                summary.append(vocaPatientDepart.getDepartName()).append(": ")
                        .append(vocaPatientDepart.getSummary()).append("\n");
            }
        }
        reportPushParam.setConclusionAndSuggest(conclusionAndSuggestList);
        reportPushParam.setDiseaseInfo(diseaseInfoList);
        reportPushParam.setSummary(summary.toString());

    }

    /**
     * 异常分类转换：三方只认 A类/B类/C类，HEMS 里的“其他异常”统一按“C类”上报，其余取值原样透传
     *
     * @param abnormalType HEMS 结论的异常分类（vocapatientconclusion.abnormaltype）
     * @return 推送三方的 diseaseType
     */
    private String convertDiseaseType(String abnormalType) {
        if (ABNORMAL_TYPE_OTHER.equals(abnormalType)) {
            return DISEASE_TYPE_C;
        }
        return abnormalType;
    }

    @Override
    public ApiResponse pushFinalReport(ReportPushDTO dto) {
        ThreadLocalUtil.setMsg(dto.getPatientCode());
        if (dto.getIdPatient() == null) {
            return ApiResponse.fail("idPatient为空");
        }
        /*VocaPatient vocaPatient = vocapatientMapper.selectByPrimaryKey(idPatient);
        if (vocaPatient == null) {
            return ApiResponse.fail("未找到体检人信息");
        }*/
        List<ConclusionAndSuggestParam> conclusionAndSuggestList = Lists.newArrayList();
        List<DiseaseInfoParam> diseaseInfoList = Lists.newArrayList();
        ReportPushParam reportPushParam = new ReportPushParam();
        reportPushParam.setConclusionAndSuggest(conclusionAndSuggestList);
        reportPushParam.setDiseaseInfo(diseaseInfoList);
        reportPushParam.setPatientCode(dto.getPatientCode());
        Integer firstInspectionDoctorId = dto.getIdFinalExam();
        if (firstInspectionDoctorId == null) {
            throw new MyBusinessException(-1, "初检人员ID为空");
        }
        DictUser dictUser = dictUserMapper.selectByPrimaryKey(firstInspectionDoctorId);
        if (dictUser == null) {
            throw new MyBusinessException(-1, "未查询到初检人员信息");
        }
        String firstInspectionDoctorCode = dictUser.getThirdIdUser();
        Integer idFinalJudgment = dto.getIdFinalJudgment();
        if (idFinalJudgment == null) {
            throw new MyBusinessException(-1, "终检人员id为空");
        }
        DictUser finalInspectionDoctor = dictUserMapper.selectByPrimaryKey(idFinalJudgment);
        if (finalInspectionDoctor == null) {
            throw new MyBusinessException(-1, "未查询到终审人员信息");
        }
        String finalInspectionDoctorCode = finalInspectionDoctor.getThirdIdUser();
        String finalInspectionTime = StringUtils.isNotBlank(dto.getFinalJudgmentTime())
                ? dto.getFinalJudgmentTime() : DateUtil.now();
        reportPushParam.setFinalInspectionTime(finalInspectionTime);
        reportPushParam.setFinalInspectionDoctorId(finalInspectionDoctorCode);
        reportPushParam.setFinalInspectionDoctorName(dto.getFinalJudgmentName());
        reportPushParam.setFirstInspectionDoctorId(firstInspectionDoctorCode);
        String firstInspectionTime = StringUtils.isNotBlank(dto.getFinalExamTime())
                ? dto.getFinalExamTime() : DateUtil.now();
        reportPushParam.setFirstInspectionTime(firstInspectionTime);
        reportPushParam.setFirstInspectionDoctorName(dto.getFinalExamName());
        setConclusion(reportPushParam, dto);
        reportPushParam.setState("3");

        try {
            String url = zhongkeApiProperties.getApiHost() + ThirdConstant.API_SYNC_GENERAL_CONCLUSIONS;
            ThirdApiResponse<String> response = pushConclusionWithRetry(url, reportPushParam, "终审推送");
            if (response.getCode() == 200){
                return ApiResponse.ok("主检推送成功");
            }else {
                return ApiResponse.fail("主检推送失败: " + response.getMessage());
            }
        }catch (Exception e){
            return ApiResponse.fail("主检推送异常");
        }finally {
            ThreadLocalUtil.removeMsg();
        }
    }

    @Override
    public ApiResponse rejectInspection(RejectInspectionRequestVO requestVO) {
        return ApiResponse.ok("");
    }

    /**
     * 主检结论推送，按 patientCode 加分布式锁保证同一体检号的初检/终检推送顺序进行；
     * 调用出现任何异常（连接失败、读取超时、响应解析失败等）均自动重试，
     * 每次失败后等待 PUSH_RETRY_INTERVAL_MS 再重试，最多尝试 PUSH_MAX_ATTEMPTS 次
     *
     * @param url              推送地址
     * @param reportPushParam  推送参数
     * @param logMessage       日志标识
     * @return 三方响应
     */
    private ThirdApiResponse<String> pushConclusionWithRetry(String url, ReportPushParam reportPushParam, String logMessage) {
        String patientCode = reportPushParam.getPatientCode();
        // 相同体检号的初检推送、终检推送必须顺序进行，按 patientCode 加锁
        String lockKey = PUSH_LOCK_KEY_PREFIX + patientCode;
        String lockValue = UUID.randomUUID().toString();
        long deadline = System.currentTimeMillis() + PUSH_LOCK_WAIT_TIMEOUT_MS;
        while (!redisUtil.getLock(lockKey, lockValue, PUSH_LOCK_EXPIRE_SECONDS)) {
            if (System.currentTimeMillis() >= deadline) {
                throw new MyBusinessException(-1, "获取推送锁超时，该体检人推送繁忙: " + patientCode);
            }
            try {
                Thread.sleep(PUSH_LOCK_RETRY_INTERVAL_MS);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                throw new MyBusinessException(-1, "获取推送锁被中断: " + patientCode);
            }
        }
        try {
            for (int attempt = 1; attempt <= PUSH_MAX_ATTEMPTS; attempt++) {
                try {
                    return httpRequestUtil.sendPost(url, reportPushParam, new TypeReference<ThirdApiResponse<String>>(){},
                            logMessage, zhongkeApiProperties.isIgnoreSslVerify(), PUSH_READ_TIMEOUT);
                } catch (Exception e) {
                    if (attempt >= PUSH_MAX_ATTEMPTS) {
                        log.error("{}，url:【{}】推送失败，已尝试{}次", logMessage, url, attempt, e);
                        throw e;
                    }
                    log.warn("{}，url:【{}】推送异常，等待{}毫秒后进行第{}次重试（最多{}次）",
                            logMessage, url, PUSH_RETRY_INTERVAL_MS, attempt + 1, PUSH_MAX_ATTEMPTS, e);
                    try {
                        Thread.sleep(PUSH_RETRY_INTERVAL_MS);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        log.warn("{}，url:【{}】重试等待被中断，终止重试", logMessage, url, ie);
                        throw e;
                    }
                }
            }
            throw new MyBusinessException(-1, logMessage + "失败");
        } finally {
            // 释放锁（仅释放自己持有的锁）
            redisUtil.releaseLock(lockKey, lockValue);
        }
    }
}
