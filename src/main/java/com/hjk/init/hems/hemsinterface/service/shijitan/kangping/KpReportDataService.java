package com.hjk.init.hems.hemsinterface.service.shijitan.kangping;

import com.hjk.init.hems.hemsinterface.domain.bo.ApiResponse;
import com.hjk.init.hems.hemsinterface.client.shijitan.kangping.KangpingClient;
import com.hjk.init.hems.hemsinterface.domain.bo.KangPingResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.weining.KpConclusionAndSuggestParam;
import com.hjk.init.hems.hemsinterface.domain.bo.weining.KpDiseaseInfoParam;
import com.hjk.init.hems.hemsinterface.domain.bo.weining.KpReportPushParam;
import com.hjk.init.hems.hemsinterface.domain.bo.weining.KpThirdConstant;
import com.hjk.init.hems.hemsinterface.domain.bo.zhongke.KpAuditDetail;
import com.hjk.init.hems.hemsinterface.domain.bo.zhongke.KpPatientAuditInfo;
import com.hjk.init.hems.hemsinterface.domain.bo.zhongke.KpRejectInfo;
import com.hjk.init.hems.hemsinterface.domain.dto.common.KpCancelInspectionDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.common.KpReportPushDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.common.RejectInitialInspectionDTO;
import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpDictUser;
import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpGeneralDictDepart;
import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpGeneralVocaPatient;
import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpGeneralVocaPatientDepart;
import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpGeneralVocapatientconclusion;
import com.hjk.init.hems.hemsinterface.domain.vo.KpRejectInspectionRequestVO;
import com.hjk.init.hems.hemsinterface.exceptions.MyBusinessException;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpDictUserMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpGeneralDictDepartMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpGeneralVocaPatientDepartMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpGeneralVocaPatientMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpGeneralVocapatientconclusionMapper;
import com.hjk.init.hems.hemsinterface.util.KpThreadLocalUtil;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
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
import org.springframework.context.annotation.Profile;

@Slf4j
@Service
@Profile({"shijitan", "shijitan-dev"})
public class KpReportDataService {
    private static final String API_INITIAL_INSPECTION_REJECT = "/open/report/status";

    @Resource
    private KpGeneralVocaPatientMapper vocapatientMapper;

    @Resource
    private KpGeneralVocapatientconclusionMapper vocapatientconclusionMapper;

    @Resource
    private KpDictUserMapper dictUserMapper;

    @Resource
    private KpGeneralVocaPatientDepartMapper vocaPatientDepartMapper;

    @Resource
    private KpGeneralDictDepartMapper dictdepartMapper;

    @Resource
    private KangpingClient kangpingClient;

    public ApiResponse rejectInitialInspection(RejectInitialInspectionDTO requestVO) {
        try {
            KpGeneralVocaPatient vocaPatient = vocapatientMapper.selectByPrimaryKey(requestVO.getIdPatient());
            if (vocaPatient == null) {
                return ApiResponse.fail("体检人不存在: " + requestVO.getIdPatient());
            }
            KpPatientAuditInfo patientAuditInfo = new KpPatientAuditInfo();
            KpAuditDetail auditDetail = new KpAuditDetail();

            patientAuditInfo.setPatientCode(vocaPatient.getPatientCode());
            patientAuditInfo.setStatus("1");
            patientAuditInfo.setAuditInfo(auditDetail);
            List<KpRejectInfo> list = Lists.newArrayList();
            KpRejectInfo rejectInfo = new KpRejectInfo();
            KpDictUser dictUser = dictUserMapper.selectByPrimaryKey(requestVO.getOperateId());
            if (dictUser == null) {
                return ApiResponse.fail("操作医生信息不存在: " + requestVO.getOperateId());
            }
            rejectInfo.setRejectOperateId(dictUser.getThirdIdUser());
            rejectInfo.setRejectTime(DateUtil.now());
            rejectInfo.setRejectReson(requestVO.getRefuseReason());
            list.add(rejectInfo);
            auditDetail.setRejectInfos(list);

            KpThreadLocalUtil.setMsg(vocaPatient.getPatientCode());
            KangPingResponse<Object> response = kangpingClient.postReportOperation(
                    API_INITIAL_INSPECTION_REJECT, patientAuditInfo);
            if (response.getCode() == 200) {
                return ApiResponse.ok("打回初审成功");
            } else {
                return ApiResponse.fail("打回初审失败: " + response.getMessage());
            }
        } catch (Exception e) {
            log.error("打回初审异常", e);
            return ApiResponse.fail("打回初审异常");
        } finally {
            KpThreadLocalUtil.removeMsg();
        }
    }

    public ApiResponse cancelFirstInspection(KpCancelInspectionDTO dto) {
        try {
            String refuseDoctorId = dto.getRefuseDoctorId();
            if (StrUtil.isBlank(refuseDoctorId)) {
                throw new MyBusinessException(-1, "医生id不能为空");
            }
            Example example = new Example(KpDictUser.class);
            example.createCriteria().andEqualTo("thirdIdUser", refuseDoctorId);
            KpDictUser dictUser = dictUserMapper.selectOneByExample(example);
            if (dictUser == null) {
                throw new MyBusinessException(-1, "未查询到初检人员信息");
            }
            dto.setRefuseDoctorId(dictUser.getThirdIdUser());
            KpThreadLocalUtil.setMsg(dto.getPatientCode());
            KangPingResponse<Object> response = kangpingClient.postReportOperation(
                    KpThirdConstant.API_INITIAL_INSPECTION_CANCEL, dto);
            if (response.getCode() == 200){
                return ApiResponse.ok("取消初检成功");
            }else {
                return ApiResponse.fail("取消初检失败: " + response.getMessage());
            }
        }catch (Exception e){
            log.error("取消初检异常: ", e);
            return ApiResponse.fail("取消初检异常");
        }
    }

    public ApiResponse cancelFinalInspection(KpCancelInspectionDTO dto) {
        try {
            String refuseDoctorId = dto.getRefuseDoctorId();
            if (StrUtil.isBlank(refuseDoctorId)) {
                throw new MyBusinessException(-1, "医生id不能为空");
            }
            Example example = new Example(KpDictUser.class);
            example.createCriteria().andEqualTo("thirdIdUser", refuseDoctorId);
            KpDictUser dictUser = dictUserMapper.selectOneByExample(example);
            if (dictUser == null) {
                throw new MyBusinessException(-1, "未查询到初检人员信息");
            }
            dto.setRefuseDoctorId(dictUser.getThirdIdUser());
            KpThreadLocalUtil.setMsg(dto.getPatientCode());
            KangPingResponse<Object> response = kangpingClient.postReportOperation(
                    KpThirdConstant.API_FINAL_INSPECTION_CANCEL, dto);
            if (response.getCode() == 200){
                return ApiResponse.ok("取消终检成功");
            }else {
                return ApiResponse.fail("取消终检失败: " + response.getMessage());
            }
        }catch (Exception e){
            log.error("取消终检异常: ", e);
            return ApiResponse.fail("取消终检异常");
        }
    }

    public ApiResponse pushInitialReport(KpReportPushDTO dto) {
        KpThreadLocalUtil.setMsg(dto.getPatientCode());
        if (dto.getIdPatient() == null) {
            return ApiResponse.fail("idPatient为空");
        }
        /*KpGeneralVocaPatient vocaPatient = vocapatientMapper.selectByPrimaryKey(idPatient);
        if (vocaPatient == null) {
            return ApiResponse.fail("未找到体检人信息");
        }*/
        List<KpConclusionAndSuggestParam> conclusionAndSuggestList = Lists.newArrayList();
        List<KpDiseaseInfoParam> diseaseInfoList = Lists.newArrayList();
        KpReportPushParam reportPushParam = new KpReportPushParam();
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
        reportPushParam.setFirstInspectionTime(DateUtil.parse(firstExamTime).toString("yyyyMMddHH:mm:ss"));
        reportPushParam.setFirstInspectionDoctorName(dto.getFinalExamName());
        setConclusion(reportPushParam, dto);
        reportPushParam.setState("2");
        try {
            KangPingResponse<Object> response = kangpingClient.postReportOperation(
                    KpThirdConstant.API_SYNC_GENERAL_CONCLUSIONS, reportPushParam);
            if (response.getCode() == 200){
                return ApiResponse.ok("主检推送成功");
            }else {
                return ApiResponse.fail("主检推送失败: " + response.getMessage());
            }
        }catch (Exception e){
            log.error("主检推送异常: ", e);
            return ApiResponse.fail("主检推送异常");
        }finally {
            KpThreadLocalUtil.removeMsg();
        }
    }

    private void setConclusion(KpReportPushParam reportPushParam, KpReportPushDTO dto) {
        Map<Integer, KpGeneralDictDepart> departMap = dictdepartMapper.selectAll().stream().collect(Collectors.toMap(KpGeneralDictDepart::getIdDepart, Function.identity()));

        Example example = new Example(KpGeneralVocapatientconclusion.class);
        example.createCriteria().andEqualTo("idPatient", dto.getIdPatient())
                .andEqualTo("isState","1")
                .andIn("isMerge", Lists.newArrayList(0, 1))// 被合并结论不推送
                .andEqualTo("deleted",0);
        List<KpGeneralVocapatientconclusion> vocapatientconclusionList = vocapatientconclusionMapper.selectByExample(example);
        List<KpConclusionAndSuggestParam> conclusionAndSuggestList = Lists.newArrayList();
        List<KpDiseaseInfoParam> diseaseInfoList = Lists.newArrayList();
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
        for (KpGeneralVocapatientconclusion vocapatientconclusion : vocapatientconclusionList) {

            KpConclusionAndSuggestParam conclusionAndSuggest = new KpConclusionAndSuggestParam();
            conclusionAndSuggest.setConclusionName(vocapatientconclusion.getConclusionName());
            conclusionAndSuggest.setSuggest(vocapatientconclusion.getSuggest());
            conclusionAndSuggest.setDiseaseExplain(vocapatientconclusion.getAnalysis());
            conclusionAndSuggest.setConclusionOrder(vocapatientconclusion.getDisplayOrder());
            conclusionAndSuggest.setPatientConclusionId(String.valueOf(vocapatientconclusion.getIdPatientconclusion()));
            if (vocapatientconclusion.getIsMerge() != null){
                conclusionAndSuggest.setIsMerge(vocapatientconclusion.getIsMerge());
            }
            if(vocapatientconclusion.getIDPatientConclusionMerge() != null){
                conclusionAndSuggest.setPPatientConclusionId(vocapatientconclusion.getIDPatientConclusionMerge());
            }


            KpGeneralDictDepart dictDepart = departMap.getOrDefault(vocapatientconclusion.getIdDepart(), new KpGeneralDictDepart());
            conclusionAndSuggest.setDeptCode(dictDepart.getThirdIdDepart());
            conclusionAndSuggestList.add(conclusionAndSuggest);

            KpDiseaseInfoParam diseaseInfo = new KpDiseaseInfoParam();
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
            diseaseInfo.setIsHepatitisb(KpWeiningDiseaseInfoFlagUtil.hepatitisb(vocapatientconclusion.getConclusionName()));
            diseaseInfo.setDangerValue(KpWeiningDiseaseInfoFlagUtil.dangerValue(vocapatientconclusion.getIsDangerValue()));

            diseaseInfoList.add(diseaseInfo);
        }
        if (StrUtil.isNotBlank(dto.getSummary())) {
            reportPushParam.setSummary(dto.getSummary());
        } else {
            StringBuilder summary = new StringBuilder();
            Example vpdExample = new Example(KpGeneralVocaPatientDepart.class);
            vpdExample.createCriteria().andEqualTo("idPatient", dto.getIdPatient());
            List<KpGeneralVocaPatientDepart> vocaPatientDeparts = vocaPatientDepartMapper.selectByExample(vpdExample);
            for (KpGeneralVocaPatientDepart vocaPatientDepart : vocaPatientDeparts) {
                if (StrUtil.isNotBlank(vocaPatientDepart.getSummary())){
                    summary.append(vocaPatientDepart.getSummary()).append("\n");
                }
            }
            reportPushParam.setSummary(summary.toString());
        }
        reportPushParam.setConclusionAndSuggest(conclusionAndSuggestList);
        reportPushParam.setDiseaseInfo(diseaseInfoList);

    }

    public ApiResponse pushFinalReport(KpReportPushDTO dto) {
        KpThreadLocalUtil.setMsg(dto.getPatientCode());
        if (dto.getIdPatient() == null) {
            return ApiResponse.fail("idPatient为空");
        }
        /*KpGeneralVocaPatient vocaPatient = vocapatientMapper.selectByPrimaryKey(idPatient);
        if (vocaPatient == null) {
            return ApiResponse.fail("未找到体检人信息");
        }*/
        List<KpConclusionAndSuggestParam> conclusionAndSuggestList = Lists.newArrayList();
        List<KpDiseaseInfoParam> diseaseInfoList = Lists.newArrayList();
        KpReportPushParam reportPushParam = new KpReportPushParam();
        reportPushParam.setConclusionAndSuggest(conclusionAndSuggestList);
        reportPushParam.setDiseaseInfo(diseaseInfoList);
        reportPushParam.setPatientCode(dto.getPatientCode());

        String firstInspectionDoctorCode = dto.getFinalExamCode();
        if (org.apache.commons.lang3.StringUtils.isBlank(firstInspectionDoctorCode)) {
            throw new MyBusinessException(-1, "初检人员code为空");
        }
        String finalInspectionDoctorCode = dto.getFinalJudgmentCode();
        if (org.apache.commons.lang3.StringUtils.isBlank(finalInspectionDoctorCode)) {
            throw new MyBusinessException(-1, "终检人员code为空");
        }
        String firstExamTime = StringUtils.isNotBlank(dto.getFinalJudgmentTime())
                ? dto.getFinalJudgmentTime() : DateUtil.now();
        reportPushParam.setFinalInspectionTime(DateUtil.parse(firstExamTime).toString("yyyyMMddHH:mm:ss"));
        reportPushParam.setFinalInspectionDoctorId(finalInspectionDoctorCode);
        reportPushParam.setFinalInspectionDoctorName(dto.getFinalJudgmentName());
        reportPushParam.setFirstInspectionDoctorId(firstInspectionDoctorCode);
        String firstInspectionTime = StringUtils.isNotBlank(dto.getFinalExamTime())
                ? dto.getFinalExamTime() : DateUtil.now();
        reportPushParam.setFirstInspectionTime(DateUtil.parse(firstInspectionTime).toString("yyyyMMddHH:mm:ss"));
        reportPushParam.setFirstInspectionDoctorName(dto.getFinalExamName());
        setConclusion(reportPushParam, dto);
        reportPushParam.setState("3");

        try {
            KangPingResponse<Object> response = kangpingClient.postReportOperation(
                    KpThirdConstant.API_SYNC_GENERAL_CONCLUSIONS, reportPushParam);
            if (response.getCode() == 200){
                return ApiResponse.ok("主检推送成功");
            }else {
                return ApiResponse.fail("主检推送失败: " + response.getMessage());
            }
        }catch (Exception e){
            log.error("主检推送异常: ", e);
            return ApiResponse.fail("主检推送异常");
        }finally {
            KpThreadLocalUtil.removeMsg();
        }
    }

    public ApiResponse rejectInspection(KpRejectInspectionRequestVO requestVO) {
        return ApiResponse.ok("");
    }

    public ApiResponse initialReviewPass(JSONObject dto) {
        try {
            KangPingResponse<Object> response = kangpingClient.postReportOperation(
                    KpThirdConstant.API_INITIAL_REVIEW_PASS, dto);
            if (response != null && response.getCode() != null && response.getCode() == 200) {
                return ApiResponse.ok("初审通过同步成功", response.getRsp());
            } else {
                String msg = response != null ? response.getMessage() : "三方无响应";
                return ApiResponse.fail("初审通过同步失败: " + msg);
            }
        } catch (Exception e) {
            log.error("初审通过同步异常: ", e);
            return ApiResponse.fail("初审通过同步异常");
        }
    }
}
