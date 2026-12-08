package com.hjk.init.hems.hemsinterface.service.donghua.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.hjk.init.hems.hemsinterface.domain.bo.*;
import com.hjk.init.hems.hemsinterface.domain.bo.donghua.*;
import com.hjk.init.hems.hemsinterface.domain.dto.common.CancelInspectionDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.common.DepartNoteDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.common.RejectInitialInspectionDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.common.ReportPushDTO;
import com.hjk.init.hems.hemsinterface.domain.tr.*;
import com.hjk.init.hems.hemsinterface.domain.vo.RejectInspectionRequestVO;
import com.hjk.init.hems.hemsinterface.exceptions.MyBusinessException;
import com.hjk.init.hems.hemsinterface.mapper.tr.*;
import com.hjk.init.hems.hemsinterface.service.donghua.DictDataService;
import com.hjk.init.hems.hemsinterface.service.donghua.DonghuaWebServiceClient;
import com.hjk.init.hems.hemsinterface.service.donghua.ReportDataService;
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
@Service("donghuaReportDataService")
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
    private ThirdDictConclusionMapper thirdDictConclusionMapper;
    @Resource
    private CalendarDataSyncRecordMapper calendarDataSyncRecordMapper;
    @Resource
    private PrintTemplateConfigMapper printTemplateConfigMapper;
    @Resource
    private DictDataService dictDataService;
    @Resource
    private DonghuaWebServiceClient donghuaWebServiceClient;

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
     * 结论确实没有关联科室时的 stationCode 兜底值（取不到科室默认给 101）
     */
    private static final String DEFAULT_STATION_CODE = "101";

    private static final Map<Integer, String> numStrMap = ImmutableMap.<Integer, String>builder()
            .put(1, "一、")
            .put(2, "二、")
            .put(3, "三、").build();


    /**
     * 打回初审(驳回分科) → RP006 状态变更，auditType = RejectToInitial
     * 实现方式与取消主检(cancelFirstInspection)保持一致
     */
    @Override
    public ApiResponse rejectInitialInspection(RejectInitialInspectionDTO dto) {
        try {
            DictUser dictUser = dictUserMapper.selectByPrimaryKey(dto.getOperateId());
            if (dictUser == null){
                return ApiResponse.fail("操作医生信息不存在: " + dto.getOperateId());
            }
            ThreadLocalUtil.setMsg(dto.getPatientCode());
            RequestSubmitNewResult rejectResult = donghuaWebServiceClient.requestSubmitNew(
                    ThirdConstant.RP_STATUS_CHANGE,
                    buildRp006CancelParam(dto.getPatientCode(), "RejectToInitial",
                            dictUser.getThirdIdUser(), dictUser.getUsername(), DateUtil.now(),
                            dto.getRefuseReason()));
            if (rejectResult != null && rejectResult.isSuccess()){
                return ApiResponse.ok("打回初审(驳回分科)成功");
            }
            return ApiResponse.fail("打回初审(驳回分科)失败: " + (rejectResult == null ? "调用无应答" : rejectResult.getResultDesc()));
        }catch (Exception e){
            log.error("打回初审(驳回分科)异常", e);
            return ApiResponse.fail("打回初审(驳回分科)异常");
        }
    }

    @Override
    public ApiResponse cancelFirstInspection(CancelInspectionDTO dto) {
        try {
//            DictUser dictUser = dictUserMapper.selectByPrimaryKey(dto.getOperateId());
//            if (dictUser == null){
//                return ApiResponse.fail("操作医生信息不存在: " + dto.getOperateId());
//            }
            ThreadLocalUtil.setMsg(dto.getPatientCode());
            RequestSubmitNewResult cancelResult = donghuaWebServiceClient.requestSubmitNew(
                    ThirdConstant.RP_STATUS_CHANGE,
                    buildRp006CancelParam(dto.getPatientCode(), "CancelFisrt",
                            dto.getOperateId(), dto.getOperateName(), DateUtil.now(),
                            dto.getNote()));
            if (cancelResult != null && cancelResult.isSuccess()){
                return ApiResponse.ok("取消主检成功");
            }
            return ApiResponse.fail("取消主检失败: " + (cancelResult == null ? "调用无应答" : cancelResult.getResultDesc()));
        }catch (Exception e){
            log.error("取消初检异常", e);
            return ApiResponse.fail("取消初检异常");
        }
    }

    @Override
    public ApiResponse cancelFinalInspection(CancelInspectionDTO dto) {
        try {
//            DictUser dictUser = dictUserMapper.selectByPrimaryKey(dto.getOperateId());
//            if (dictUser == null){
//                return ApiResponse.fail("操作医生信息不存在: " + dto.getOperateId());
//            }
            ThreadLocalUtil.setMsg(dto.getPatientCode());
            RequestSubmitNewResult cancelResult = donghuaWebServiceClient.requestSubmitNew(
                    ThirdConstant.RP_STATUS_CHANGE,
                    buildRp006CancelParam(dto.getPatientCode(), "CancelSecond",
                            dto.getOperateId(), dto.getOperateName(), DateUtil.now(),
                            dto.getNote()));
            if (cancelResult != null && cancelResult.isSuccess()){
                return ApiResponse.ok("取消终审成功");
            }
            return ApiResponse.fail("取消终审失败: " + (cancelResult == null ? "调用无应答" : cancelResult.getResultDesc()));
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
            // TODO[东华对接] 主检推送暂定 auditType=SecondAdudit(二审)；HPNo/综述/医生字段来源待现场确认
            RequestSubmitNewResult pushResult = donghuaWebServiceClient.requestSubmitNew(
                    ThirdConstant.RP_PUSH_REPORT,
                    buildRp005PushParam(reportPushParam, "FirstAudit"));
            if (pushResult == null || !pushResult.isSuccess()){
                return ApiResponse.fail("主检结论推送失败: " + (pushResult == null ? "调用无应答" : pushResult.getResultDesc()));
            }
            // 推送结论成功后不再调用状态推送
            return ApiResponse.ok("主检推送成功");
        }catch (Exception e){
            log.error("", e);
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
        // 东华结论库ID映射：结论名 → ThirdDictConclusion.ThirdId（用于 RP005 diagnosisList.DHDictionaryId）
        Map<String, String> thirdIdByNameMap = buildThirdIdByNameMap(vocapatientconclusionList);
        // 科室第三方编码映射：vpd.idDepart → vpd.thirdIdDepart（用于 RP005 diagnosisList.stationCode）
        Example vpdExample = new Example(VocaPatientDepart.class);
        vpdExample.createCriteria().andEqualTo("idPatient", dto.getIdPatient());
        List<VocaPatientDepart> vocaPatientDeparts = vocaPatientDepartMapper.selectByExample(vpdExample);
        Map<Integer, String> stationCodeByDepartMap = new HashMap<>();
        for (VocaPatientDepart vpd : vocaPatientDeparts) {
            if (vpd.getIdDepart() != null && StrUtil.isNotBlank(vpd.getThirdIdDepart())) {
                stationCodeByDepartMap.putIfAbsent(vpd.getIdDepart(), vpd.getThirdIdDepart());
            }
        }
        // 合并结论 → 子结论（被合并结论）映射：合并结论自身 ID_Depart 可能为空，
        // stationCode 需回退取子结论科室（IS_Merge=2 且 ID_PatientConclusion_merge=合并结论ID）
        Map<Integer, List<Vocapatientconclusion>> mergeChildConclusionMap =
                buildMergeChildConclusionMap(dto.getIdPatient(), vocapatientconclusionList);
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
            String suggest = vocapatientconclusion.getAnalysis() + "\n\n" + vocapatientconclusion.getSuggest();
            conclusionAndSuggest.setSuggest(suggest);
            conclusionAndSuggest.setDiseaseExplain(vocapatientconclusion.getAnalysis());
            conclusionAndSuggest.setConclusionOrder(vocapatientconclusion.getDisplayOrder());
            conclusionAndSuggest.setPatientConclusionId(String.valueOf(vocapatientconclusion.getIdPatientconclusion()));
            // RP005 diagnosisCode 优先取 ID_Conclusion，为空时回退 ID_PATIENTCONCLUSION
            conclusionAndSuggest.setIdConclusion(vocapatientconclusion.getIdConclusion() == null
                    ? null : String.valueOf(vocapatientconclusion.getIdConclusion()));
            if (vocapatientconclusion.getIsMerge() != null){
                conclusionAndSuggest.setIsMerge(vocapatientconclusion.getIsMerge());
            }
            if(vocapatientconclusion.getIDPatientConclusionMerge() != null){
                conclusionAndSuggest.setPPatientConclusionId(vocapatientconclusion.getIDPatientConclusionMerge());
            }

            conclusionAndSuggest.setGuidance("");
            // RP005 diagnosisList 用：结论依据(阳性结果值) + 东华结论库ID + 科室第三方ID
            conclusionAndSuggest.setConclusionBasis(vocapatientconclusion.getConclusionBasis());
            conclusionAndSuggest.setDhdictionaryId(thirdIdByNameMap.get(vocapatientconclusion.getConclusionName()));
            // stationCode：vpc.idDepart 关联 vpd.thirdIdDepart；合并结论 idDepart 为空时回退取子结论科室
            String stationCode = resolveStationCode(
                    vocapatientconclusion, mergeChildConclusionMap, stationCodeByDepartMap);
            // 兜底：结论确实没有关联科室（取值为空）时默认赋值 101
            conclusionAndSuggest.setStationCode(StrUtil.isBlank(stationCode)
                    ? DEFAULT_STATION_CODE : stationCode);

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
            RequestSubmitNewResult pushResult = donghuaWebServiceClient.requestSubmitNew(
                    ThirdConstant.RP_PUSH_REPORT,
                    buildRp005PushParam(reportPushParam, "SecondAdudit"));
            if (pushResult == null || !pushResult.isSuccess()){
                return ApiResponse.fail("终审结论推送失败: " + (pushResult == null ? "调用无应答" : pushResult.getResultDesc()));
            }

            // 推送结论成功后不再调用状态推送
            return ApiResponse.ok("终审推送成功");
        } catch (Exception e){
            return ApiResponse.fail("主检推送异常");
        } finally {
            ThreadLocalUtil.removeMsg();
        }
    }

    /**
     * 构造 RP005(回传总检结果) 的 RequestParam：
     * HPNo=体检号(patientCode)，suammry=综述(ReportPushParam.summary，见 setConclusion)，
     * firstAuditDoctorCode/Name=一审医生(取 firstInspectionDoctor*)。
     * TODO[东华对接] 字段来源为暂定，待现场实测确认。
     */
    /**
     * 构造 RP005(回传总检结果) 的 RequestParam（按 2026-09-17 文档重新组装）
     * <p>映射约定（用户确认）：一审=初检、二审=终检、终审本期不传；
     * diagnosisCode 与 DHDictionaryId 同值；positiveResult=结论 Basis；HepatitisBFlag 暂固定 "0"；levelCode/levelDesc 本期不传。</p>
     */
    private Map<String, Object> buildRp005PushParam(ReportPushParam reportPushParam, String auditType) {
        Map<String, Object> param = new LinkedHashMap<>();
        param.put("HPNo", reportPushParam.getPatientCode());
        param.put("suammry", reportPushParam.getSummary());
        param.put("auditType", auditType);
        // 一审 = 初检
        param.put("firstAuditDoctorCode", reportPushParam.getFirstInspectionDoctorId());
        param.put("firstAuditDoctorName", reportPushParam.getFirstInspectionDoctorName());
        param.put("firstAduitDateTime", reportPushParam.getFirstInspectionTime());
        // 二审 = 终检
        param.put("secondDoctorCode", reportPushParam.getFinalInspectionDoctorId());
        param.put("secondtAuditDoctorName", reportPushParam.getFinalInspectionDoctorName());
        param.put("secondAduitDateTime", reportPushParam.getFinalInspectionTime());
        // finalAuditDoctorCode/Name/finalAduitDateTime：本期不传
        // 主检结论集合
        param.put("diagnosisList", buildDiagnosisList(reportPushParam));
        return param;
    }

    /**
     * RP005 diagnosisList 组装：由本人体检结论（ConclusionAndSuggestParam）生成
     * 字段：DHDictionaryId / sort / diagnosisCode(=DHDictionaryId) / diagnosisDesc / advice / HepatitisBFlag / positiveResult
     * <p>包级可见，便于单元测试。</p>
     */
    static List<Map<String, Object>> buildDiagnosisList(ReportPushParam reportPushParam) {
        List<Map<String, Object>> diagnosisList = new ArrayList<>();
        if (reportPushParam == null || CollUtil.isEmpty(reportPushParam.getConclusionAndSuggest())) {
            return diagnosisList;
        }
        for (ConclusionAndSuggestParam conclusion : reportPushParam.getConclusionAndSuggest()) {
            if (conclusion == null) {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("DHDictionaryId", conclusion.getDhdictionaryId());
            item.put("sort", conclusion.getConclusionOrder());
            // stationCode：科室第三方编码（vpc.idDepart 关联 vpd.thirdIdDepart）
            item.put("stationCode", conclusion.getStationCode());
            // diagnosisCode：优先取 vpc 的 ID_Conclusion，为空则取 ID_PATIENTCONCLUSION
            item.put("diagnosisCode", StrUtil.isNotBlank(conclusion.getIdConclusion())
                    ? conclusion.getIdConclusion() : conclusion.getPatientConclusionId());
            item.put("diagnosisDesc", conclusion.getConclusionName());
            item.put("advice", conclusion.getSuggest());
            // 暂固定 "0"（RP001 的 YGFlag 未落库）
            item.put("HepatitisBFlag", "0");
            // 阳性结果值 = vpc.conclusionBasis（结论依据）
            item.put("positiveResult", StrUtil.isBlank(conclusion.getConclusionBasis()) ? conclusion.getConclusionName() : conclusion.getConclusionBasis());
            diagnosisList.add(item);
        }
        return diagnosisList;
    }

    /**
     * 结论名 → 东华结论库ID（ThirdDictConclusion.ThirdId，仅取 isState=1）
     */
    private Map<String, String> buildThirdIdByNameMap(List<Vocapatientconclusion> conclusions) {
        Map<String, String> map = new HashMap<>();
        if (CollUtil.isEmpty(conclusions)) {
            return map;
        }
        Set<String> names = conclusions.stream()
                .map(Vocapatientconclusion::getConclusionName)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.toSet());
        if (names.isEmpty()) {
            return map;
        }
        Example example = new Example(ThirdDictConclusion.class);
        example.createCriteria().andIn("conclusionName", names).andEqualTo("isState", "1");
        for (ThirdDictConclusion third : thirdDictConclusionMapper.selectByExample(example)) {
            if (StrUtil.isNotBlank(third.getConclusionName()) && StrUtil.isNotBlank(third.getThirdId())) {
                map.putIfAbsent(third.getConclusionName(), third.getThirdId());
            }
        }
        return map;
    }

    /**
     * 查询被合并的子结论（IS_Merge=2 且 ID_PatientConclusion_merge 指向合并结论），
     * 按合并结论ID分组，组内按子结论ID升序。仅当本次存在合并结论时才查询，避免多余 DB 访问。
     */
    private Map<Integer, List<Vocapatientconclusion>> buildMergeChildConclusionMap(
            Integer idPatient, List<Vocapatientconclusion> conclusions) {
        if (CollUtil.isEmpty(conclusions)) {
            return Collections.emptyMap();
        }
        List<Integer> mergeConclusionIds = conclusions.stream()
                .filter(t -> t.getIsMerge() != null && t.getIsMerge() == 1)
                .map(Vocapatientconclusion::getIdPatientconclusion)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (mergeConclusionIds.isEmpty()) {
            return Collections.emptyMap();
        }
        Example childExample = new Example(Vocapatientconclusion.class);
        // 不限制 Deleted/IS_State：历史数据状态可能不一致，且子结论仅用于取科室，不影响推送范围
        childExample.createCriteria().andEqualTo("idPatient", idPatient)
                .andEqualTo("isMerge", 2)
                .andIn("iDPatientConclusionMerge", mergeConclusionIds);
        childExample.setOrderByClause("ID_PatientConclusion ASC");
        List<Vocapatientconclusion> childConclusions = vocapatientconclusionMapper.selectByExample(childExample);
        if (CollUtil.isEmpty(childConclusions)) {
            return Collections.emptyMap();
        }
        return childConclusions.stream()
                .filter(t -> t.getIDPatientConclusionMerge() != null)
                .sorted(Comparator.comparingInt(t -> t.getIdPatientconclusion() == null
                        ? Integer.MAX_VALUE : t.getIdPatientconclusion()))
                .collect(Collectors.groupingBy(Vocapatientconclusion::getIDPatientConclusionMerge));
    }

    /**
     * 解析结论的 stationCode（科室第三方编码）：
     * <p>1. 优先用结论自身 ID_Depart 关联 VocaPatientDepart.thirdIdDepart；</p>
     * <p>2. 合并结论(IS_Merge=1)自身 ID_Depart 为空/取不到时，按子结论ID升序取第一个能解析出
     * 三方编码的子结论科室；子结论也取不到时返回空（保持原有“取不到则为空”行为）。</p>
     */
    private String resolveStationCode(Vocapatientconclusion conclusion,
                                      Map<Integer, List<Vocapatientconclusion>> mergeChildConclusionMap,
                                      Map<Integer, String> stationCodeByDepartMap) {
        String stationCode = conclusion.getIdDepart() == null
                ? null : stationCodeByDepartMap.get(conclusion.getIdDepart());
        if (StrUtil.isNotBlank(stationCode)
                || conclusion.getIsMerge() == null || conclusion.getIsMerge() != 1) {
            return stationCode;
        }
        List<Vocapatientconclusion> childConclusions =
                mergeChildConclusionMap.get(conclusion.getIdPatientconclusion());
        if (CollUtil.isEmpty(childConclusions)) {
            return stationCode;
        }
        for (Vocapatientconclusion child : childConclusions) {
            if (child.getIdDepart() == null) {
                continue;
            }
            String childStationCode = stationCodeByDepartMap.get(child.getIdDepart());
            if (StrUtil.isNotBlank(childStationCode)) {
                return childStationCode;
            }
        }
        return stationCode;
    }

    /**
     * 构造 RP006(状态变更) 的 RequestParam：HPNo/auditType/doctorCode/doctorName/dateTime/remark
     * auditType 枚举：CancelFisrt/CancelSecond/CancelFinal/RejectToInitial/RejectToFirst/RejectToSecond
     * remark：备注，驳回时需注明驳回原因（2026-09-17 文档新增）
     */
    private Map<String, Object> buildRp006CancelParam(String hpNo, String auditType,
                                                      String doctorCode, String doctorName, String dateTime,
                                                      String remark) {
        Map<String, Object> param = new LinkedHashMap<>();
        param.put("HPNo", hpNo);
        param.put("auditType", auditType);
        param.put("doctorCode", doctorCode);
        param.put("doctorName", doctorName);
        param.put("dateTime", dateTime);
        param.put("remark", remark);
        return param;
    }

    @Override
    public ApiResponse rejectInspection(RejectInspectionRequestVO requestVO) {
        return ApiResponse.ok("");
    }
}
