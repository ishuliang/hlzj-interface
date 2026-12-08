package com.hjk.init.hems.hemsinterface.service.tianfangda.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.TypeReference;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.hjk.init.hems.hemsinterface.domain.bo.*;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.*;
import com.hjk.init.hems.hemsinterface.domain.dto.common.CancelInspectionDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.common.RejectInitialInspectionDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.common.ReportPushDTO;
import com.hjk.init.hems.hemsinterface.domain.tr.*;
import com.hjk.init.hems.hemsinterface.domain.vo.RejectInspectionRequestVO;
import com.hjk.init.hems.hemsinterface.exceptions.MyBusinessException;
import com.hjk.init.hems.hemsinterface.mapper.tr.*;
import com.hjk.init.hems.hemsinterface.service.tianfangda.DictDataService;
import com.hjk.init.hems.hemsinterface.service.tianfangda.HealthProblemTypeNormalizer;
import com.hjk.init.hems.hemsinterface.service.tianfangda.ReportDataService;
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
@Service("tianfangdaReportDataService")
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
    private VocaPatientCheckDepartConflictMapper vocaPatientCheckDepartConflictMapper;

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
    private TianfangdaApiProperties tianfangdaApiProperties;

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
            String url = tianfangdaApiProperties.getApiHost() + ThirdConstant.API_INITIAL_INSPECTION_REJECT;
            ThirdApiResponse<String> response = httpRequestUtil.sendPost(url, patientAuditInfo, new TypeReference<ThirdApiResponse<String>>(){}, "打回初审", tianfangdaApiProperties.isIgnoreSslVerify());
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
            String url = tianfangdaApiProperties.getApiHost() + ThirdConstant.API_INITIAL_INSPECTION_CANCEL;
            ThirdApiResponse<String> response = httpRequestUtil.sendPost(url, patientAuditInfo, new TypeReference<ThirdApiResponse<String>>(){}, "取消初检", tianfangdaApiProperties.isIgnoreSslVerify());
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
            String url = tianfangdaApiProperties.getApiHost() + ThirdConstant.API_FINAL_INSPECTION_CANCEL;
            ThirdApiResponse<String> response = httpRequestUtil.sendPost(url, patientAuditInfo, new TypeReference<ThirdApiResponse<String>>(){}, "取消终检", tianfangdaApiProperties.isIgnoreSslVerify());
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
            String url = tianfangdaApiProperties.getApiHost() + ThirdConstant.API_SYNC_GENERAL_CONCLUSIONS;
            Map<String, String> map = new HashMap<>();
            String jsonData = JSON.toJSONString(reportPushParam, SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullStringAsEmpty);
            map.put("jsonData", jsonData);
            ThirdApiResponse<String> response = httpRequestUtil.sendPost(url, map, new TypeReference<ThirdApiResponse<String>>(){}, "主检推送", tianfangdaApiProperties.isIgnoreSslVerify());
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

    /**
     * 填充质控数据节点：数据来源后端业务库 VocaPatientCheckDepartConflict 表，按 IdPatient 关联本次体检记录。
     * <p>
     * 推送三方的 idDepart、idFeeItem 已转换为三方编码（分别取自已收费项 vpd.thirdIdDepart、vpfi.thirdFeeCode）。
     * 查询失败只记录日志，不阻断报告推送；无数据时推送空数组，保证第三方节点结构稳定。
     *
     * @param reportPushParam    推送参数
     * @param idPatient          主检系统患者记录ID
     * @param thirdFeeCodeMap    收费项ID -> 三方收费项编码（vpfi.thirdFeeCode）
     * @param thirdIdDepartMap   科室ID -> 三方科室编码（vpd.thirdIdDepart）
     */
    private void setQualityControlData(ReportPushParam reportPushParam, Integer idPatient,
                                       Map<Integer, String> thirdFeeCodeMap,
                                       Map<Integer, String> thirdIdDepartMap) {
        reportPushParam.setQualityControlData(Lists.newArrayList());
        if (idPatient == null) {
            return;
        }
        try {
            Example example = new Example(VocaPatientCheckDepartConflict.class);
            example.createCriteria().andEqualTo("idPatient", idPatient);
            // 按记录ID升序，保证每次推送顺序稳定
            example.orderBy("idPatientDepartConflict").asc();
            List<VocaPatientCheckDepartConflict> conflicts = vocaPatientCheckDepartConflictMapper.selectByExample(example);
            if (CollUtil.isEmpty(conflicts)) {
                return;
            }
            List<QualityControlDataParam> dataList = conflicts.stream().map(conflict -> {
                QualityControlDataParam param = new QualityControlDataParam();
                param.setIdPatientDepartConflict(conflict.getIdPatientDepartConflict());
                param.setIdPatient(conflict.getIdPatient());
                // idDepart/idFeeItem 均输出三方编码（与三方约定：不再输出主检内部ID）
                param.setIdDepart(thirdIdDepartMap.get(conflict.getIdDepart()));
                param.setDepartName(conflict.getDepartName());
                param.setConflictType(conflict.getConflictType());
                param.setConflictTypeName(conflict.getConflictTypeName());
                param.setConflictContent(conflict.getConflictContent());
                param.setConfidenceScore(conflict.getConfidenceScore());
                param.setConflictExamItem(conflict.getConflictExamItem());
                param.setConflictSummary(conflict.getConflictSummary());
                param.setExamItemName(conflict.getExamItemName());
                param.setOperateTime(conflict.getOperateTime());
                // idFeeItem：从 ConflictData 解析第一个非空值，再转为三方收费项编码
                Integer idFeeItem = parseFirstIdFeeItem(conflict.getConflictData());
                param.setIdFeeItem(idFeeItem == null ? null : thirdFeeCodeMap.get(idFeeItem));
                return param;
            }).collect(Collectors.toList());
            reportPushParam.setQualityControlData(dataList);
        } catch (Exception e) {
            log.error("查询质控数据异常, idPatient:{}", idPatient, e);
        }
    }

    /**
     * 从 ConflictData JSON 数组中解析第一个非空的 idFeeItem
     *
     * @param conflictData JSON 数组字符串，元素含 idFeeItem（可能为 null）
     * @return 第一个非空 idFeeItem，解析不到返回 null
     */
    private Integer parseFirstIdFeeItem(String conflictData) {
        if (StrUtil.isBlank(conflictData)) {
            return null;
        }
        try {
            JSONArray array = JSON.parseArray(conflictData);
            if (CollUtil.isEmpty(array)) {
                return null;
            }
            for (int i = 0; i < array.size(); i++) {
                JSONObject item = array.getJSONObject(i);
                if (item == null) {
                    continue;
                }
                Integer idFeeItem = item.getInteger("idFeeItem");
                if (idFeeItem != null) {
                    return idFeeItem;
                }
            }
        } catch (Exception e) {
            log.warn("解析ConflictData中的idFeeItem失败，conflictData:{}", conflictData, e);
        }
        return null;
    }

    private void setConclusion(ReportPushParam reportPushParam, ReportPushDTO dto) {
        Map<Integer, DictDepart> departMap = dictdepartMapper.selectAll().stream().collect(Collectors.toMap(DictDepart::getIdDepart, Function.identity()));

        Example example = new Example(Vocapatientconclusion.class);
        example.createCriteria().andEqualTo("idPatient", dto.getIdPatient())
                .andEqualTo("isState","1")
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

        // 批量查询检查项目，用于填充itemIds、三方收费项编码/小结（合并结论需补充子结论的检查项）
        List<Integer> patientExamItemIds = vocapatientconclusionList.stream()
                .map(Vocapatientconclusion::getIdPatientexamitem)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        // 合并结论：补充子结论（被合并结论）的检查项
        List<Integer> mergeConclusionIds = vocapatientconclusionList.stream()
                .filter(t -> t.getIsMerge() != null && t.getIsMerge() == 1)
                .map(Vocapatientconclusion::getIdPatientconclusion)
                .collect(Collectors.toList());
        Map<Integer, List<Vocapatientconclusion>> childConclusionMap = Collections.emptyMap();
        if (CollUtil.isNotEmpty(mergeConclusionIds)) {
            Example childExample = new Example(Vocapatientconclusion.class);
            childExample.createCriteria().andEqualTo("idPatient", dto.getIdPatient())
                    .andEqualTo("isMerge", 2)
                    .andIn("iDPatientConclusionMerge", mergeConclusionIds);
            List<Vocapatientconclusion> childConclusions = vocapatientconclusionMapper.selectByExample(childExample);
            if (CollUtil.isNotEmpty(childConclusions)) {
                childConclusionMap = childConclusions.stream()
                        .collect(Collectors.groupingBy(Vocapatientconclusion::getIDPatientConclusionMerge));
                childConclusions.stream().map(Vocapatientconclusion::getIdPatientexamitem)
                        .filter(Objects::nonNull)
                        .forEach(patientExamItemIds::add);
            }
        }
        Map<Integer, VocaPatientExamItem> examItemMap = Collections.emptyMap();
        if (CollUtil.isNotEmpty(patientExamItemIds)) {
            Example examItemExample = new Example(VocaPatientExamItem.class);
            examItemExample.createCriteria().andIn("idPatientExamItem", patientExamItemIds);
            examItemMap = vocaPatientExamItemMapper.selectByExample(examItemExample)
                    .stream().collect(Collectors.toMap(VocaPatientExamItem::getIdPatientExamItem, Function.identity(), (v1, v2) -> v1));
        }

        // 批量查询收费项（vpfi）与科室（vpd），用于取三方编码
        Example feeItemExample = new Example(VocaPatientFeeItem.class);
        feeItemExample.createCriteria().andEqualTo("idPatient", dto.getIdPatient());
        List<VocaPatientFeeItem> vocaPatientFeeItems = vocaPatientFeeItemMapper.selectByExample(feeItemExample);
        Map<Integer, VocaPatientFeeItem> feeItemMap = vocaPatientFeeItems.stream()
                .collect(Collectors.toMap(VocaPatientFeeItem::getIdPatientFeeItem, Function.identity(), (v1, v2) -> v1));
        Example vpdExample = new Example(VocaPatientDepart.class);
        vpdExample.createCriteria().andEqualTo("idPatient", dto.getIdPatient());
        List<VocaPatientDepart> vocaPatientDeparts = vocaPatientDepartMapper.selectByExample(vpdExample);
        Map<Integer, VocaPatientDepart> vocaPatientDepartMap = vocaPatientDeparts.stream()
                .collect(Collectors.toMap(VocaPatientDepart::getIdDepart, Function.identity(), (v1, v2) -> v1));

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
            conclusionAndSuggest.setDiseaseType(vocapatientconclusion.getAbnormaltype());
            conclusionAndSuggest.setConclusionBasis(vocapatientconclusion.getConclusionBasis());
            conclusionAndSuggest.setSubDisplayOrder(vocapatientconclusion.getSubDisplayOrder());
            conclusionAndSuggest.setSubIsMaster(vocapatientconclusion.getSubIsMaster());
            conclusionAndSuggest.setConclusionMergeBasis(vocapatientconclusion.getConclusionMergeBasis());
            conclusionAndSuggest.setAddType(vocapatientconclusion.getAddType());
            conclusionAndSuggest.setHealthProblemType(
                    HealthProblemTypeNormalizer.normalize(vocapatientconclusion.getHealthProblemType()));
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
            // 填充三方项目id
            if (vocapatientconclusion.getIdPatientexamitem() != null) {
                VocaPatientExamItem examItem = examItemMap.get(vocapatientconclusion.getIdPatientexamitem());
                if (examItem != null && StrUtil.isNotBlank(examItem.getInterfaceCode1())) {
                    conclusionAndSuggest.setItemIds(Collections.singletonList(examItem.getInterfaceCode1()));
                }
            }
            // 填充三方厂商科室编码、收费项编码、收费项小结（合并结论需补充子结论的检查项）
            List<Integer> conclusionExamItemIds = Lists.newArrayList();
            if (vocapatientconclusion.getIdPatientexamitem() != null) {
                conclusionExamItemIds.add(vocapatientconclusion.getIdPatientexamitem());
            }
            List<Vocapatientconclusion> childConclusions = childConclusionMap.getOrDefault(
                    vocapatientconclusion.getIdPatientconclusion(), Collections.emptyList());
            for (Vocapatientconclusion childConclusion : childConclusions) {
                if (childConclusion.getIdPatientexamitem() != null) {
                    conclusionExamItemIds.add(childConclusion.getIdPatientexamitem());
                }
            }
            List<String> deptCodes = Lists.newArrayList();
            List<String> feeItemCodes = Lists.newArrayList();
            List<String> feeItemSummaries = Lists.newArrayList();
            Set<Integer> handledFeeItemIds = Sets.newHashSet();
            for (Integer examItemId : conclusionExamItemIds) {
                VocaPatientExamItem examItem = examItemMap.get(examItemId);
                if (examItem == null || examItem.getIdPatientFeeItem() == null) {
                    continue;
                }
                // 同一收费项下可能有多个检查项，按收费项去重
                if (!handledFeeItemIds.add(examItem.getIdPatientFeeItem())) {
                    continue;
                }
                VocaPatientFeeItem feeItem = feeItemMap.get(examItem.getIdPatientFeeItem());
                if (feeItem == null || StrUtil.isBlank(feeItem.getThirdFeeCode())) {
                    continue;
                }
                feeItemCodes.add(feeItem.getThirdFeeCode());
                feeItemSummaries.add(feeItem.getSummary());
                Integer deptId = examItem.getIdDepart() != null ? examItem.getIdDepart() : vocapatientconclusion.getIdDepart();
                VocaPatientDepart vocaPatientDepart = vocaPatientDepartMap.get(deptId);
                deptCodes.add(vocaPatientDepart != null ? vocaPatientDepart.getThirdIdDepart() : null);
            }
            if (CollUtil.isNotEmpty(feeItemCodes)) {
                conclusionAndSuggest.setDeptCodes(deptCodes);
                conclusionAndSuggest.setFeeItemCodes(feeItemCodes);
                conclusionAndSuggest.setFeeItemSummaries(feeItemSummaries);
            }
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
        for (VocaPatientDepart vocaPatientDepart : vocaPatientDeparts) {
            if (StrUtil.isNotBlank(vocaPatientDepart.getSummary())){
                summary.append(vocaPatientDepart.getDepartName()).append(": ")
                        .append(vocaPatientDepart.getSummary()).append("\n");
            }
        }
        reportPushParam.setConclusionAndSuggest(conclusionAndSuggestList);
        reportPushParam.setDiseaseInfo(diseaseInfoList);
        reportPushParam.setSummary(summary.toString());
        // 质控数据节点：来源 VocaPatientCheckDepartConflict，按 idPatient 关联本次体检
        // idDepart/idFeeItem 需转换为三方编码，索引取自本次体检已收费项与科室（vpfi/vpd）
        Map<Integer, String> thirdFeeCodeMap = new HashMap<>();
        for (VocaPatientFeeItem feeItem : vocaPatientFeeItems) {
            if (feeItem.getIdFeeItem() != null && StrUtil.isNotBlank(feeItem.getThirdFeeCode())) {
                thirdFeeCodeMap.putIfAbsent(feeItem.getIdFeeItem(), feeItem.getThirdFeeCode());
            }
        }
        Map<Integer, String> thirdIdDepartMap = new HashMap<>();
        for (VocaPatientDepart depart : vocaPatientDeparts) {
            if (depart.getIdDepart() != null && StrUtil.isNotBlank(depart.getThirdIdDepart())) {
                thirdIdDepartMap.putIfAbsent(depart.getIdDepart(), depart.getThirdIdDepart());
            }
        }
        setQualityControlData(reportPushParam, dto.getIdPatient(), thirdFeeCodeMap, thirdIdDepartMap);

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
        String finalInspectionDoctorCode = dictUser.getThirdIdUser();
        Integer idFinalJudgment = dto.getIdFinalJudgment();
        if (idFinalJudgment == null) {
            throw new MyBusinessException(-1, "终检人员id为空");
        }
        DictUser finalInspectionDoctor = dictUserMapper.selectByPrimaryKey(idFinalJudgment);
        if (finalInspectionDoctor == null) {
            throw new MyBusinessException(-1, "未查询到终审人员信息");
        }
        String firstInspectionDoctorCode = finalInspectionDoctor.getThirdIdUser();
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
            String url = tianfangdaApiProperties.getApiHost() + ThirdConstant.API_SYNC_GENERAL_CONCLUSIONS;
            Map<String, String> map = new HashMap<>();
            String jsonData = JSON.toJSONString(reportPushParam, SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullStringAsEmpty);
            map.put("jsonData", jsonData);
            ThirdApiResponse<String> response = httpRequestUtil.sendPost(url, map, new TypeReference<ThirdApiResponse<String>>(){}, "终审推送", tianfangdaApiProperties.isIgnoreSslVerify());
            if (response.getCode() == 200){
                return ApiResponse.ok("终审推送成功");
            }else {
                return ApiResponse.fail("终审推送失败: " + response.getMessage());
            }
        }catch (Exception e){
            return ApiResponse.fail("终审推送异常");
        }finally {
            ThreadLocalUtil.removeMsg();
        }
    }

    @Override
    public ApiResponse rejectInspection(RejectInspectionRequestVO requestVO) {
        return ApiResponse.ok("");
    }
}
