package com.hjk.init.hems.hemsinterface.service.tiaoding.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.TypeReference;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.hjk.init.hems.hemsinterface.domain.bo.*;
import com.hjk.init.hems.hemsinterface.domain.bo.tiaoding.*;
import com.hjk.init.hems.hemsinterface.domain.dto.common.CancelInspectionDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.common.DepartNoteDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.common.RejectInitialInspectionDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.common.ReportPushDTO;
import com.hjk.init.hems.hemsinterface.domain.tr.*;
import com.hjk.init.hems.hemsinterface.domain.vo.RejectInspectionRequestVO;
import com.hjk.init.hems.hemsinterface.exceptions.MyBusinessException;
import com.hjk.init.hems.hemsinterface.mapper.tr.*;
import com.hjk.init.hems.hemsinterface.service.tiaoding.DictDataService;
import com.hjk.init.hems.hemsinterface.service.tiaoding.ReportDataService;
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
@Service("tiaodingReportDataService")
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
    private TiaodingApiProperties tiaodingApiProperties;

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
            patientAuditInfo.setStatus("4");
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
            String url = tiaodingApiProperties.getApiHost() + ThirdConstant.API_INITIAL_INSPECTION_REJECT;
            ThirdApiResponse<String> response = httpRequestUtil.sendPost(url, patientAuditInfo, new TypeReference<ThirdApiResponse<String>>(){}, "打回初审", tiaodingApiProperties.isIgnoreSslVerify());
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
            patientAuditInfo.setStatus("1");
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
            String url = tiaodingApiProperties.getApiHost() + ThirdConstant.API_INITIAL_INSPECTION_CANCEL;
            ThirdApiResponse<String> response = httpRequestUtil.sendPost(url, patientAuditInfo, new TypeReference<ThirdApiResponse<String>>(){}, "取消初检", tiaodingApiProperties.isIgnoreSslVerify());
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
            patientAuditInfo.setStatus("2");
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
            String url = tiaodingApiProperties.getApiHost() + ThirdConstant.API_FINAL_INSPECTION_CANCEL;
            ThirdApiResponse<String> response = httpRequestUtil.sendPost(url, patientAuditInfo, new TypeReference<ThirdApiResponse<String>>(){}, "取消终检", tiaodingApiProperties.isIgnoreSslVerify());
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
//        VocaPatient vocaPatient = vocapatientMapper.selectByPrimaryKey(dto.getIdPatient());
//       if (vocaPatient == null) {
////            return ApiResponse.fail("未找到体检人信息");
////        }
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
        reportPushParam.setFirstInspectionDoctorId(dictUser.getThirdIdUser());
        String firstInspectionTime = StringUtils.isNotBlank(dto.getFinalExamTime())
                ? dto.getFinalExamTime() : DateUtil.now();
        reportPushParam.setFirstInspectionTime(firstInspectionTime);
        reportPushParam.setFirstInspectionDoctorName(dictUser.getUsername());
        setConclusion(reportPushParam, dto);
        reportPushParam.setStatus("2");

        try {
            String url = tiaodingApiProperties.getApiHost() + ThirdConstant.API_SYNC_GENERAL_CONCLUSIONS;
            ThirdApiResponse<String> response = httpRequestUtil.sendPost(url, reportPushParam, new TypeReference<ThirdApiResponse<String>>(){}, "主检推送", tiaodingApiProperties.isIgnoreSslVerify());
            if (response.getCode() != 200){
                return ApiResponse.fail("主检结论推送失败: " + response.getMessage());
            }
            // 推送状态
            return sendStatus(reportPushParam);
        }catch (Exception e){
            log.error("", e);
            return ApiResponse.fail("主检推送异常");
        }finally {
            ThreadLocalUtil.removeMsg();
        }
    }

    private ApiResponse sendStatus(ReportPushParam reportPushParam) {
        try {
            PatientAuditInfo patientAuditInfo = new PatientAuditInfo();
            AuditDetail auditDetail = new AuditDetail();

            patientAuditInfo.setPatientCode(reportPushParam.getPatientCode());
            patientAuditInfo.setStatus(reportPushParam.getStatus());
            patientAuditInfo.setAuditInfo(auditDetail);
            List<RejectInfo> list = Lists.newArrayList();
            RejectInfo rejectInfo = new RejectInfo();
            rejectInfo.setRejectOperateId("");
            rejectInfo.setRejectTime("");
            rejectInfo.setRejectReson("");
            list.add(rejectInfo);
            auditDetail.setFirstCheckOperateId(reportPushParam.getFirstInspectionDoctorId());
            auditDetail.setFirstCheckOperateTime(reportPushParam.getFirstInspectionTime());
            auditDetail.setFinalCheckAssignId(reportPushParam.getFinalInspectionDoctorId());
            auditDetail.setFinalCheckOperateTime(reportPushParam.getFinalInspectionTime());
            auditDetail.setRejectInfos(list);

            ThreadLocalUtil.setMsg(reportPushParam.getPatientCode());
            String url = tiaodingApiProperties.getApiHost() + ThirdConstant.API_REPORT_STATUS;
            ThirdApiResponse<String> response = httpRequestUtil.sendPost(url, patientAuditInfo, new TypeReference<ThirdApiResponse<String>>(){}, "推送主检状态", tiaodingApiProperties.isIgnoreSslVerify());
            if (response.getCode() == 200){
                return ApiResponse.ok("主检推送成功");
            }else {
                return ApiResponse.fail("主检状态推送失败: " + response.getMessage());
            }
        }catch (Exception e){
            log.error("取消终检异常", e);
            return ApiResponse.fail("主检状态推送异常");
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
        for (Vocapatientconclusion vocapatientconclusion : vocapatientconclusionList) {
            Example example1 = new Example(DictConclusion.class);
            example1.createCriteria().andEqualTo("conclusionName", vocapatientconclusion.getConclusionName());
            // List<DictConclusion> dictConclusions = dictConclusionMapper.selectByExample(example1);

            ConclusionAndSuggestParam conclusionAndSuggest = new ConclusionAndSuggestParam();
            String conclusionName = StrUtil.replace(vocapatientconclusion.getConclusionName(), "\n", "；");
            conclusionAndSuggest.setConclusionName(conclusionName);
            String suggest = vocapatientconclusion.getSuggest() + "\n\n" + vocapatientconclusion.getAnalysis();
            conclusionAndSuggest.setSuggest(suggest);
            conclusionAndSuggest.setDiseaseExplain(vocapatientconclusion.getAnalysis());
            conclusionAndSuggest.setConclusionOrder(vocapatientconclusion.getDisplayOrder());
            conclusionAndSuggest.setPatientConclusionId(String.valueOf(vocapatientconclusion.getIdPatientconclusion()));
            if (vocapatientconclusion.getIsMerge() != null){
                conclusionAndSuggest.setIsMerge(vocapatientconclusion.getIsMerge());
            }
            if(vocapatientconclusion.getIDPatientConclusionMerge() != null){
                conclusionAndSuggest.setPPatientConclusionId(vocapatientconclusion.getIDPatientConclusionMerge());
            }

            conclusionAndSuggest.setGuidance("");


            DictDepart dictDepart = departMap.getOrDefault(vocapatientconclusion.getIdDepart(), new DictDepart());
            conclusionAndSuggest.setDeptCode(dictDepart.getThirdIdDepart());
            conclusionAndSuggestList.add(conclusionAndSuggest);

            DiseaseInfoParam diseaseInfo = new DiseaseInfoParam();
            diseaseInfo.setDiseaseName(conclusionName);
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
                summary.append(vocaPatientDepart.getSummary()).append("\n");
            }
        }
        reportPushParam.setSummary(StrUtil.isBlank(summary) ? "未见明显异常" : summary.toString());
        // reportPushParam.setHealthResult(healthResult + "\n" + healthResult4 );
        reportPushParam.setConclusionAndSuggest(conclusionAndSuggestList);
        reportPushParam.setDiseaseInfo(diseaseInfoList);
        // reportPushParam.setHealthSuggest(healthSuggest.toString());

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
        Integer idFinalJudgment = dto.getIdFinalJudgment();
        if (idFinalJudgment == null) {
            throw new MyBusinessException(-1, "终检人员id为空");
        }
        DictUser finalInspectionDoctor = dictUserMapper.selectByPrimaryKey(idFinalJudgment);
        if (finalInspectionDoctor == null) {
            throw new MyBusinessException(-1, "未查询到终审人员信息");
        }
        String finalJudgmentTime = StringUtils.isNotBlank(dto.getFinalJudgmentTime())
                ? dto.getFinalJudgmentTime() : DateUtil.now();
        reportPushParam.setFinalInspectionTime(finalJudgmentTime);
        reportPushParam.setFinalInspectionDoctorId(finalInspectionDoctor.getThirdIdUser());
        reportPushParam.setFinalInspectionDoctorName(finalInspectionDoctor.getUsername());
        reportPushParam.setFirstInspectionDoctorId(dictUser.getThirdIdUser());
        String firstInspectionTime = StringUtils.isNotBlank(dto.getFinalExamTime())
                ? dto.getFinalExamTime() : DateUtil.now();
        reportPushParam.setFirstInspectionTime(firstInspectionTime);
        reportPushParam.setFirstInspectionDoctorName(dictUser.getUsername());
        setConclusion(reportPushParam, dto);
        reportPushParam.setStatus("3");

        try {
            String url = tiaodingApiProperties.getApiHost() + ThirdConstant.API_SYNC_GENERAL_CONCLUSIONS;
            ThirdApiResponse<String> response = httpRequestUtil.sendPost(url, reportPushParam, new TypeReference<ThirdApiResponse<String>>(){}, "主检推送", tiaodingApiProperties.isIgnoreSslVerify());
            if (response.getCode() != 200){
                return ApiResponse.fail("主检结论推送失败: " + response.getMessage());
            }

            return sendStatus(reportPushParam);
        } catch (Exception e){
            return ApiResponse.fail("主检推送异常");
        } finally {
            ThreadLocalUtil.removeMsg();
        }
    }

    @Override
    public ApiResponse rejectInspection(RejectInspectionRequestVO requestVO) {
        return ApiResponse.ok("");
    }
}
