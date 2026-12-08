package com.hjk.init.hems.hemsinterface.service.tiaoding.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.io.FileUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.TypeReference;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.hjk.init.hems.hemsinterface.domain.bo.ApiResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.ConclusionAndSuggest;
import com.hjk.init.hems.hemsinterface.domain.bo.ExamItemCheckUrl;
import com.hjk.init.hems.hemsinterface.domain.bo.ExaminationFormDepartImportBO;
import com.hjk.init.hems.hemsinterface.domain.bo.ExaminationFormFeeItemImportBO;
import com.hjk.init.hems.hemsinterface.domain.bo.ExaminationFormImportBO;
import com.hjk.init.hems.hemsinterface.domain.bo.ExaminationFormItemImportBO;
import com.hjk.init.hems.hemsinterface.domain.bo.ThirdApiResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.tiaoding.ThirdConstant;
import com.hjk.init.hems.hemsinterface.domain.bo.tiaoding.TiaodingApiProperties;
import com.hjk.init.hems.hemsinterface.domain.dto.PatientExportDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.VerifyReportDTO;
import com.hjk.init.hems.hemsinterface.domain.tr.*;
import com.hjk.init.hems.hemsinterface.mapper.tr.*;
import com.hjk.init.hems.hemsinterface.service.tiaoding.TestService;
import com.hjk.init.hems.hemsinterface.util.HttpRequestUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author zlp
 * @description
 * @since 2025/5/19
 */

@Slf4j
@Service("tiaodingTestService")
public class TestServiceImpl implements TestService {
    @Resource
    private HttpRequestUtil httpRequestUtil;
    @Resource
    private TiaodingApiProperties tiaodingApiProperties;
    @Resource
    private VocapatientMapper vocapatientMapper;
    @Resource
    private VocaPatientDepartMapper vocaPatientDepartMapper;
    @Resource
    private VocaPatientFeeItemMapper vocaPatientFeeItemMapper;
    @Resource
    private VocaPatientExamItemMapper vocaPatientExamItemMapper;
    @Resource
    private VocapatientconclusionMapper vocapatientconclusionMapper;
    @Resource
    private VocaPatientExamItemPictureMapper vocaPatientExamItemPictureMapper;
    @Resource
    private DictDepartMapper dictDepartMapper;
    @Resource
    private DictFeeItemMapper dictFeeItemMapper;
    @Resource
    private DictExamItemMapper dictExamItemMapper;
    @Resource
    private DictFeeExamMapper dictFeeExamMapper;
    @Resource
    private DictConclusionMapper dictConclusionMapper;
    @Resource
    private VocaPatientExtendMapper vocaPatientExtendMapper;
    @Resource
    private DictUserMapper dictUserMapper;
    @Override
    public ApiResponse reportData(String patientCode) {
        Map<String, String> map = Maps.newHashMap();
        map.put("patientCode", patientCode);
        ThirdApiResponse<VerifyReportDTO> response = null;
        try {
            String url = tiaodingApiProperties.getApiHost() +  ThirdConstant.API_DANGER_VALUE;
            response = httpRequestUtil.sendPost(url, map, new TypeReference<ThirdApiResponse<VerifyReportDTO>>(){}, "主检系统读取报告信息", tiaodingApiProperties.isIgnoreSslVerify());
            if (!Objects.equals(response.getCode(), 200)){
                return ApiResponse.fail("主检系统读取报告信息失败");
            }
        }catch (Exception e){
            log.info("主检系统读取报告信息异常");
            return ApiResponse.fail("主检系统读取报告信息异常");
        }

        return ApiResponse.ok("成功", response);
    }

    @Override
    public void exportPatientJson(HttpServletResponse response, List<String> patientCodes) {
        if (CollectionUtil.isEmpty(patientCodes)){
            return;
        }
        Example example = new Example(VocaPatient.class);
        example.createCriteria().andIn("patientCode", patientCodes);
        List<VocaPatient> vocaPatientList = vocapatientMapper.selectByExample(example);
        List<Integer> vocaPatientIds = vocaPatientList.stream().map(VocaPatient::getIdPatient).collect(Collectors.toList());
        Example vpeQuery = new Example(VocaPatientExtend.class);
        vpeQuery.createCriteria().andIn("idPatient", vocaPatientIds);
        List<VocaPatientExtend> vocaPatientExtends = vocaPatientExtendMapper.selectByExample(vpeQuery);
        Example departQuery = new Example(VocaPatientDepart.class);
        departQuery.createCriteria().andIn("idPatient", vocaPatientIds);
        List<VocaPatientDepart> vocaPatientDeparts = vocaPatientDepartMapper.selectByExample(departQuery);
        Example vpfiQuery = new Example(VocaPatientFeeItem.class);
        vpfiQuery.createCriteria().andIn("idPatient", vocaPatientIds);
        List<VocaPatientFeeItem> vocaPatientFeeItems = vocaPatientFeeItemMapper.selectByExample(vpfiQuery);
        Example vpeiQuery = new Example(VocaPatientExamItem.class);
        vpeiQuery.createCriteria().andIn("idPatient", vocaPatientIds);
        List<VocaPatientExamItem> vocaPatientExamItems = vocaPatientExamItemMapper.selectByExample(vpeiQuery);
        Example vpcQuery = new Example(Vocapatientconclusion.class);
        vpcQuery.createCriteria().andIn("idPatient", vocaPatientIds);
        List<Vocapatientconclusion> vocapatientconclusions = vocapatientconclusionMapper.selectByExample(vpcQuery);
        PatientExportDTO patientExportDTO = new PatientExportDTO();
        patientExportDTO.setVocaPatientList(vocaPatientList);
        patientExportDTO.setVocaPatientDeparts(vocaPatientDeparts);
        patientExportDTO.setVocaPatientFeeItems(vocaPatientFeeItems);
        patientExportDTO.setVocaPatientExamItems(vocaPatientExamItems);
        patientExportDTO.setVocapatientconclusions(vocapatientconclusions);
        patientExportDTO.setVocaPatientExtends(vocaPatientExtends);

        // 字典数据
        // 科室表
        Example ddQuery = new Example(DictDepart.class);
        List<Integer> vpdIds = vocaPatientDeparts.stream().map(VocaPatientDepart::getIdDepart).collect(Collectors.toList());
        List<DictDepart> dictdeparts = Lists.newArrayList();
        if (CollectionUtil.isNotEmpty(vpdIds)){
            ddQuery.createCriteria().andIn("idDepart", vpdIds);
            dictdeparts = dictDepartMapper.selectByExample(ddQuery);
        }
        // 收费项表
        Example dfiQuery = new Example(DictFeeItem.class);
        List<Integer> vpfiIds = vocaPatientFeeItems.stream().map(VocaPatientFeeItem::getIdFeeItem).collect(Collectors.toList());
        List<DictFeeItem> dictFeeItems = Lists.newArrayList();
        if (CollectionUtil.isNotEmpty(vpfiIds)){
            dfiQuery.createCriteria().andIn("idFeeItem", vpfiIds);
            dictFeeItems = dictFeeItemMapper.selectByExample(dfiQuery);
        }
        // 检查项表
        Example deiQuery = new Example(DictExamItem.class);
        List<Integer> vpeiIds = vocaPatientExamItems.stream().map(VocaPatientExamItem::getIdExamItem).collect(Collectors.toList());
        List<DictExamItem> dictExamItems = Lists.newArrayList();
        if (CollectionUtil.isNotEmpty(vpeiIds)){
            deiQuery.createCriteria().andIn("idExamItem", vpeiIds);
            dictExamItems = dictExamItemMapper.selectByExample(deiQuery);
        }
        // 收费项表
        Example dfeQuery = new Example(DictFeeExam.class);
        List<DictFeeExam> dictFeeExams = Lists.newArrayList();
        if (CollectionUtil.isNotEmpty(vpeiIds)){
            dfeQuery.createCriteria().andIn("idExamItem", vpeiIds);
            dictFeeExams = dictFeeExamMapper.selectByExample(dfeQuery);
        }
        // 结论表
        Example dcQuery = new Example(DictConclusion.class);
        List<Integer> vpcIds = vocapatientconclusions.stream().map(Vocapatientconclusion::getIdConclusion).collect(Collectors.toList());
        List<DictConclusion> dictConclusions = Lists.newArrayList();
        if (CollectionUtil.isNotEmpty(vpcIds)){
            dcQuery.createCriteria().andIn("idConclusion", vpcIds);
            dictConclusions = dictConclusionMapper.selectByExample(dcQuery);
        }


        patientExportDTO.setDictdeparts(dictdeparts);
        patientExportDTO.setDictFeeItems(dictFeeItems);
        patientExportDTO.setDictExamItems(dictExamItems);
        patientExportDTO.setDictFeeExams(dictFeeExams);
        patientExportDTO.setDictConclusions(dictConclusions);
        // 将patientExportDTO存储成json文件
        String json = JSON.toJSONString(patientExportDTO);
        FileUtil.writeUtf8String(json, "/app/shundelogs/patientList.json");
        // FileUtil.writeUtf8String(json, "D:\\patientList.json");
    }

    @Override
    public ApiResponse exportExaminationFormJson(List<String> patientCodes) {
        if (CollectionUtil.isEmpty(patientCodes)) {
            return ApiResponse.fail("体检编号不能为空");
        }

        Example patientQuery = new Example(VocaPatient.class);
        patientQuery.createCriteria().andIn("patientCode", patientCodes);
        List<VocaPatient> vocaPatientList = vocapatientMapper.selectByExample(patientQuery);
        if (CollectionUtil.isEmpty(vocaPatientList)) {
            return ApiResponse.fail("未查询到体检人数据");
        }

        List<Integer> vocaPatientIds = vocaPatientList.stream()
                .map(VocaPatient::getIdPatient)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        Map<Integer, VocaPatientExtend> extendMap = selectPatientExtendMap(vocaPatientIds);
        List<VocaPatientDepart> departList = selectByPatientIds(VocaPatientDepart.class, vocaPatientIds, vocaPatientDepartMapper);
        List<VocaPatientFeeItem> feeItemList = selectByPatientIds(VocaPatientFeeItem.class, vocaPatientIds, vocaPatientFeeItemMapper);
        List<VocaPatientExamItem> examItemList = selectByPatientIds(VocaPatientExamItem.class, vocaPatientIds, vocaPatientExamItemMapper);
        List<Vocapatientconclusion> conclusionList = selectByPatientIds(Vocapatientconclusion.class, vocaPatientIds, vocapatientconclusionMapper);
        List<VocaPatientExamItemPicture> pictureList = selectByPatientIds(VocaPatientExamItemPicture.class, vocaPatientIds, vocaPatientExamItemPictureMapper);

        Map<Integer, DictDepart> departDictMap = selectDictDepartMap(departList);
        Map<Integer, DictFeeItem> feeDictMap = selectDictFeeItemMap(feeItemList);
        Map<Integer, DictExamItem> examDictMap = selectDictExamItemMap(examItemList);
        Map<Integer, DictUser> userMap = selectDictUserMap(vocaPatientList);
        Map<Integer, List<VocaPatientDepart>> departGroup = departList.stream().collect(Collectors.groupingBy(VocaPatientDepart::getIdPatient));
        Map<Integer, List<VocaPatientFeeItem>> feeGroup = feeItemList.stream().collect(Collectors.groupingBy(VocaPatientFeeItem::getIdPatient));
        Map<Integer, List<VocaPatientExamItem>> examGroup = examItemList.stream().collect(Collectors.groupingBy(VocaPatientExamItem::getIdPatient));
        Map<Integer, List<Vocapatientconclusion>> conclusionGroup = conclusionList.stream().collect(Collectors.groupingBy(Vocapatientconclusion::getIdPatient));
        Map<Integer, List<VocaPatientExamItemPicture>> pictureGroup = pictureList.stream()
                .filter(picture -> picture.getIdPatientExamItem() != null)
                .collect(Collectors.groupingBy(VocaPatientExamItemPicture::getIdPatientExamItem));

        Map<String, String> exportFiles = new LinkedHashMap<>();
        String directoryPath = "/usr/local/helianHome/staticfiles/";
        File file = new File(directoryPath);
        if (!file.exists()) {
            file.mkdirs();
        }

        for (VocaPatient vocaPatient : vocaPatientList) {
            ExaminationFormImportBO examinationFormImportBO = buildExaminationFormImportBO(
                    vocaPatient,
                    extendMap.get(vocaPatient.getIdPatient()),
                    departGroup.getOrDefault(vocaPatient.getIdPatient(), Collections.emptyList()),
                    feeGroup.getOrDefault(vocaPatient.getIdPatient(), Collections.emptyList()),
                    examGroup.getOrDefault(vocaPatient.getIdPatient(), Collections.emptyList()),
                    conclusionGroup.getOrDefault(vocaPatient.getIdPatient(), Collections.emptyList()),
                    departDictMap,
                    feeDictMap,
                    examDictMap,
                    userMap,
                    pictureGroup
            );
            String jsonString = JSON.toJSONString(examinationFormImportBO);
            String fileName = vocaPatient.getPatientCode() + ".json";
            Path filePath = Paths.get(directoryPath, fileName);
            try {
                Files.write(filePath, jsonString.getBytes(StandardCharsets.UTF_8));
                exportFiles.put(vocaPatient.getPatientCode(), filePath.toString());
            } catch (IOException e) {
                log.error("导出体检JSON失败，体检编号：{}", vocaPatient.getPatientCode(), e);
                return ApiResponse.fail("导出体检JSON失败：" + vocaPatient.getPatientCode());
            }
        }
        return ApiResponse.ok("成功", exportFiles);
    }

    private ExaminationFormImportBO buildExaminationFormImportBO(VocaPatient vocaPatient,
                                                                  VocaPatientExtend extend,
                                                                  List<VocaPatientDepart> departList,
                                                                  List<VocaPatientFeeItem> feeItemList,
                                                                  List<VocaPatientExamItem> examItemList,
                                                                  List<Vocapatientconclusion> conclusionList,
                                                                  Map<Integer, DictDepart> departDictMap,
                                                                  Map<Integer, DictFeeItem> feeDictMap,
                                                                  Map<Integer, DictExamItem> examDictMap,
                                                                  Map<Integer, DictUser> userMap,
                                                                  Map<Integer, List<VocaPatientExamItemPicture>> pictureGroup) {
        ExaminationFormImportBO bo = new ExaminationFormImportBO();
        bo.setOrderCode(vocaPatient.getOrderCode());
        bo.setPatientName(vocaPatient.getPatientName());
        bo.setPatientCode(vocaPatient.getPatientCode());
        bo.setPatientIdCard(vocaPatient.getIdentityCard());
        bo.setPatientGender(vocaPatient.getSex());
        bo.setPatientPhone(vocaPatient.getPhone());
        bo.setHospitalCode(vocaPatient.getHospitalCode());
        bo.setAge(vocaPatient.getAge() == null ? null : String.valueOf(vocaPatient.getAge()));
        bo.setMarriage(vocaPatient.getMarriage());
        bo.setDepartment(vocaPatient.getDepartment());
        bo.setPatientBirthDate(vocaPatient.getBirthday());
        bo.setThirdUniquePatientNumber(vocaPatient.getThirdUniquePatientNumber());
        bo.setRegisterTime(vocaPatient.getRegisterTime());
        bo.setRegisterName(vocaPatient.getRegisterName());
        bo.setStartExamTime(vocaPatient.getStartExamTime());
        bo.setCheckFinishTime(vocaPatient.getCheckFinishTime());
        bo.setOrgId(vocaPatient.getIdOrg() == null ? null : String.valueOf(vocaPatient.getIdOrg()));
        bo.setOrgName(vocaPatient.getOrgName());
        bo.setStatus(toImportStatus(vocaPatient.getIsState()));
        DictUser firstExamUser = userMap.get(vocaPatient.getIdFinalExam());
        DictUser finalExamUser = userMap.get(vocaPatient.getIdFinalJudgment());
        bo.setFirstExamCode(firstExamUser == null ? null : firstNotBlank(firstExamUser.getThirdIdUser(), toStringOrNull(firstExamUser.getIdUser())));
        bo.setFirstExamName(firstNotBlank(firstExamUser == null ? null : firstExamUser.getUsername(), vocaPatient.getFinalExamName()));
        bo.setFirstExamTime(vocaPatient.getFinalExamTime());
        bo.setFinalExamCode(finalExamUser == null ? null : firstNotBlank(finalExamUser.getThirdIdUser(), toStringOrNull(finalExamUser.getIdUser())));
        bo.setFinalExamName(firstNotBlank(finalExamUser == null ? null : finalExamUser.getUsername(), vocaPatient.getFinalJudgmentName()));
        bo.setFinalExamTime(vocaPatient.getFinalJudgmentTime());
        bo.setPic(vocaPatient.getPic());
        bo.setFirstInspectionDoctorNamePic(vocaPatient.getFirstInspectionDoctorNamePic());
        bo.setFinalInspectionDoctorNamePic(vocaPatient.getFinalInspectionDoctorNamePic());
        bo.setThirdReportMd5(vocaPatient.getThirdReportMd5());
        bo.setInitialReviewStatus(vocaPatient.getInitialReviewStatus());
        bo.setUrgentStatus(vocaPatient.getUrgentStatus());
        if (extend != null) {
            bo.setPhysicalTypes(extend.getPhysicalTypes());
            bo.setPhysicalTypesName(extend.getPhysicalTypeName());
        }
        bo.setHospitalDepartmentList(buildDepartBOList(departList, feeItemList, examItemList, departDictMap, feeDictMap, examDictMap, pictureGroup));
        bo.setConclusionAndSuggest(buildConclusionBOList(conclusionList, departDictMap));
        return bo;
    }

    private List<ExaminationFormDepartImportBO> buildDepartBOList(List<VocaPatientDepart> departList,
                                                                  List<VocaPatientFeeItem> feeItemList,
                                                                  List<VocaPatientExamItem> examItemList,
                                                                  Map<Integer, DictDepart> departDictMap,
                                                                  Map<Integer, DictFeeItem> feeDictMap,
                                                                  Map<Integer, DictExamItem> examDictMap,
                                                                  Map<Integer, List<VocaPatientExamItemPicture>> pictureGroup) {
        Map<Integer, List<VocaPatientFeeItem>> feeByDepart = feeItemList.stream().collect(Collectors.groupingBy(VocaPatientFeeItem::getIdDepart));
        Map<Integer, List<VocaPatientExamItem>> examByFee = examItemList.stream()
                .filter(item -> item.getIdPatientFeeItem() != null)
                .collect(Collectors.groupingBy(VocaPatientExamItem::getIdPatientFeeItem));
        List<ExaminationFormDepartImportBO> result = new ArrayList<>();
        for (VocaPatientDepart depart : departList) {
            DictDepart dictDepart = departDictMap.get(depart.getIdDepart());
            ExaminationFormDepartImportBO departBO = new ExaminationFormDepartImportBO();
            departBO.setDepartmentCode(firstNotBlank(depart.getThirdIdDepart(), dictDepart == null ? null : dictDepart.getThirdIdDepart(), toStringOrNull(depart.getIdDepart())));
            departBO.setDepartmentName(firstNotBlank(depart.getDepartName(), dictDepart == null ? null : dictDepart.getDepartName()));
            departBO.setDepartmentType(dictDepart == null ? null : dictDepart.getDepartType());
            departBO.setDepartmentSummary(depart.getSummary());
            departBO.setDepartmentSummaryTime(depart.getSummaryTime());
            departBO.setDoctorCode(depart.getIdSummary() == null ? null : String.valueOf(depart.getIdSummary()));
            departBO.setIsCheck(depart.getIsState());
            departBO.setDisplayOrder(dictDepart == null ? depart.getDisplayOrder() : dictDepart.getDisplayOrder());
            List<ExaminationFormFeeItemImportBO> feeBOList = new ArrayList<>();
            for (VocaPatientFeeItem feeItem : feeByDepart.getOrDefault(depart.getIdDepart(), Collections.emptyList())) {
                feeBOList.add(buildFeeItemBO(feeItem, examByFee.getOrDefault(feeItem.getIdPatientFeeItem(), Collections.emptyList()), feeDictMap, examDictMap, pictureGroup));
            }
            departBO.setExaminationFormFeeItemImportBOList(feeBOList);
            result.add(departBO);
        }
        return result;
    }

    private ExaminationFormFeeItemImportBO buildFeeItemBO(VocaPatientFeeItem feeItem,
                                                          List<VocaPatientExamItem> examItemList,
                                                          Map<Integer, DictFeeItem> feeDictMap,
                                                          Map<Integer, DictExamItem> examDictMap,
                                                          Map<Integer, List<VocaPatientExamItemPicture>> pictureGroup) {
        DictFeeItem dictFeeItem = feeDictMap.get(feeItem.getIdFeeItem());
        ExaminationFormFeeItemImportBO feeBO = new ExaminationFormFeeItemImportBO();
        feeBO.setFeeItemCode(firstNotBlank(feeItem.getThirdFeeCode(), dictFeeItem == null ? null : dictFeeItem.getInterfaceCode1(), toStringOrNull(feeItem.getIdFeeItem())));
        feeBO.setFeeItemName(firstNotBlank(feeItem.getFeeItemName(), dictFeeItem == null ? null : dictFeeItem.getFeeItemName()));
        feeBO.setIsState(firstNotBlank(dictFeeItem == null ? null : dictFeeItem.getIsState(), feeItem.getIsExamine()));
        feeBO.setSummary(feeItem.getSummary());
        feeBO.setCheckDoctorName(feeItem.getExamineName());
        feeBO.setCheckDoctorNamePic(feeItem.getCheckDoctorNamePic());
        feeBO.setReviewDoctorName(feeItem.getReviewDoctorName());
        feeBO.setReviewDoctorNamePic(feeItem.getReviewDoctorNamePic());
        feeBO.setCheckDate(feeItem.getExamineTime());
        feeBO.setDisplayOrder(dictFeeItem == null ? null : dictFeeItem.getDisplayOrder());
        List<ExaminationFormItemImportBO> itemBOList = examItemList.stream()
                .map(item -> buildExamItemBO(item, examDictMap.get(item.getIdExamItem()), pictureGroup.getOrDefault(item.getIdPatientExamItem(), Collections.emptyList())))
                .collect(Collectors.toList());
        feeBO.setExaminationItemList(itemBOList);
        return feeBO;
    }

    private ExaminationFormItemImportBO buildExamItemBO(VocaPatientExamItem item,
                                                        DictExamItem dictExamItem,
                                                        List<VocaPatientExamItemPicture> pictureList) {
        ExaminationFormItemImportBO itemBO = new ExaminationFormItemImportBO();
        itemBO.setRptItemCode(toStringOrNull(item.getThirdItemCode()));
        itemBO.setItemCode(firstNotBlank(item.getInterfaceCode1(), dictExamItem == null ? null : dictExamItem.getInterfaceCode1(), toStringOrNull(item.getIdExamItem())));
        itemBO.setItemName(firstNotBlank(item.getExamItemName(), dictExamItem == null ? null : dictExamItem.getExamItemName()));
        itemBO.setItemImageDesc(item.getDiagnosticResult());
        itemBO.setItemAbnormalFlag(item.getLisTag());
        itemBO.setExamItemValue(item.getExamItemValue());
        itemBO.setRangeValue(item.getRangeValue());
        itemBO.setUnit(item.getUnit());
        itemBO.setExamItemNote(item.getNote());
        itemBO.setExamItemOperateId(item.getIdOperate());
        itemBO.setExamItemOperateName(item.getOperateName());
        itemBO.setExamItemOperateTime(item.getOperateTime());
        itemBO.setCheckDoctorName(item.getCheckDoctorName());
        itemBO.setCheckDoctorNamePic(item.getCheckDoctorNamePic());
        itemBO.setReviewDoctorName(item.getReviewDoctorName());
        itemBO.setReviewDoctorNamePic(item.getReviewDoctorNamePic());
        itemBO.setCheckDate(item.getCheckDate());
        itemBO.setImageNumber(item.getImageNumber());
        itemBO.setCheckNumber(item.getCheckNumber());
        itemBO.setCheckGroupName(item.getCheckGroupName());
        itemBO.setDisplayOrder(dictExamItem == null ? item.getDisplayOrder() : dictExamItem.getDisplayOrder());
        List<ExamItemCheckUrl> checkUrls = pictureList.stream().map(picture -> {
            ExamItemCheckUrl checkUrl = new ExamItemCheckUrl();
            checkUrl.setExamCheckFileUrl(picture.getPictureUrl());
            checkUrl.setExamCheckFileName(picture.getPictureCode());
            checkUrl.setExamCheckFileType(picture.getFileType() == null ? null : String.valueOf(picture.getFileType()));
            return checkUrl;
        }).collect(Collectors.toList());
        itemBO.setExamItemCheckUrls(checkUrls);
        return itemBO;
    }

    private List<ConclusionAndSuggest> buildConclusionBOList(List<Vocapatientconclusion> conclusionList,
                                                             Map<Integer, DictDepart> departDictMap) {
        return conclusionList.stream().map(conclusion -> {
            ConclusionAndSuggest bo = new ConclusionAndSuggest();
            bo.setConclusionName(conclusion.getConclusionName());
            bo.setSuggest(conclusion.getSuggest());
            bo.setType(conclusion.getHealthProblemType() == null ? null : String.valueOf(conclusion.getHealthProblemType()));
            bo.setConclusionOrder(parseInteger(conclusion.getDisplayOrder()));
            bo.setPatientConclusionId(conclusion.getIdPatientconclusion());
            bo.setPPatientConclusionId(conclusion.getIDPatientConclusionMerge());
            bo.setIsMerge(conclusion.getIsMerge());
            DictDepart dictDepart = departDictMap.get(conclusion.getIdDepart());
            bo.setDeptCode(dictDepart == null ? null : dictDepart.getThirdIdDepart());
            return bo;
        }).collect(Collectors.toList());
    }

    private Map<Integer, VocaPatientExtend> selectPatientExtendMap(List<Integer> vocaPatientIds) {
        if (CollectionUtil.isEmpty(vocaPatientIds)) {
            return new HashMap<>();
        }
        Example query = new Example(VocaPatientExtend.class);
        query.createCriteria().andIn("idPatient", vocaPatientIds);
        return vocaPatientExtendMapper.selectByExample(query).stream()
                .collect(Collectors.toMap(VocaPatientExtend::getIdPatient, Function.identity(), (first, second) -> first));
    }

    private <T> List<T> selectByPatientIds(Class<T> entityClass, List<Integer> vocaPatientIds, tk.mybatis.mapper.common.Mapper<T> mapper) {
        if (CollectionUtil.isEmpty(vocaPatientIds)) {
            return Collections.emptyList();
        }
        Example query = new Example(entityClass);
        query.createCriteria().andIn("idPatient", vocaPatientIds);
        return mapper.selectByExample(query);
    }

    private Map<Integer, DictDepart> selectDictDepartMap(List<VocaPatientDepart> departList) {
        List<Integer> ids = departList.stream().map(VocaPatientDepart::getIdDepart).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (CollectionUtil.isEmpty(ids)) {
            return new HashMap<>();
        }
        Example query = new Example(DictDepart.class);
        query.createCriteria().andIn("idDepart", ids);
        return dictDepartMapper.selectByExample(query).stream().collect(Collectors.toMap(DictDepart::getIdDepart, Function.identity(), (first, second) -> first));
    }

    private Map<Integer, DictFeeItem> selectDictFeeItemMap(List<VocaPatientFeeItem> feeItemList) {
        List<Integer> ids = feeItemList.stream().map(VocaPatientFeeItem::getIdFeeItem).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (CollectionUtil.isEmpty(ids)) {
            return new HashMap<>();
        }
        Example query = new Example(DictFeeItem.class);
        query.createCriteria().andIn("idFeeItem", ids);
        return dictFeeItemMapper.selectByExample(query).stream().collect(Collectors.toMap(DictFeeItem::getIdFeeItem, Function.identity(), (first, second) -> first));
    }

    private Map<Integer, DictExamItem> selectDictExamItemMap(List<VocaPatientExamItem> examItemList) {
        List<Integer> ids = examItemList.stream().map(VocaPatientExamItem::getIdExamItem).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (CollectionUtil.isEmpty(ids)) {
            return new HashMap<>();
        }
        Example query = new Example(DictExamItem.class);
        query.createCriteria().andIn("idExamItem", ids);
        return dictExamItemMapper.selectByExample(query).stream().collect(Collectors.toMap(DictExamItem::getIdExamItem, Function.identity(), (first, second) -> first));
    }

    private Map<Integer, DictUser> selectDictUserMap(List<VocaPatient> vocaPatientList) {
        List<Integer> ids = new ArrayList<>();
        for (VocaPatient vocaPatient : vocaPatientList) {
            if (vocaPatient.getIdFinalExam() != null) {
                ids.add(vocaPatient.getIdFinalExam());
            }
            if (vocaPatient.getIdFinalJudgment() != null) {
                ids.add(vocaPatient.getIdFinalJudgment());
            }
        }
        ids = ids.stream().distinct().collect(Collectors.toList());
        if (CollectionUtil.isEmpty(ids)) {
            return new HashMap<>();
        }
        Example query = new Example(DictUser.class);
        query.createCriteria().andIn("idUser", ids);
        return dictUserMapper.selectByExample(query).stream().collect(Collectors.toMap(DictUser::getIdUser, Function.identity(), (first, second) -> first));
    }

    private String toImportStatus(String isState) {
        if ("6".equals(isState)) {
            return "2";
        }
        if ("8".equals(isState)) {
            return "3";
        }
        return isState;
    }

    private Integer parseInteger(String value) {
        try {
            return value == null ? null : Integer.valueOf(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String toStringOrNull(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private String firstNotBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String value : values) {
            if (value != null && value.trim().length() > 0) {
                return value;
            }
        }
        return null;
    }

    @Override
    public void importPatientJson(MultipartFile file) {
        // 从file中读取出json数据，转换成PatientExportDTO
        try {
            PatientExportDTO patientExportDTO = JSON.parseObject(file.getBytes(), PatientExportDTO.class);
            List<VocaPatient> vocaPatientList = patientExportDTO.getVocaPatientList();
            Map<Integer, List<VocaPatientDepart>> vpdGroup = patientExportDTO.getVocaPatientDeparts().stream().collect(Collectors.groupingBy(VocaPatientDepart::getIdPatient));
            Map<Integer, List<VocaPatientFeeItem>> vpfiGroup = patientExportDTO.getVocaPatientFeeItems().stream().collect(Collectors.groupingBy(VocaPatientFeeItem::getIdPatient));
            Map<Integer, List<VocaPatientExamItem>> vpeiGroup = patientExportDTO.getVocaPatientExamItems().stream().collect(Collectors.groupingBy(VocaPatientExamItem::getIdPatient));
            Map<Integer, List<Vocapatientconclusion>> vpcGroup = patientExportDTO.getVocapatientconclusions().stream().collect(Collectors.groupingBy(Vocapatientconclusion::getIdPatient));
            Map<Integer, VocaPatientExtend> vpeMap = patientExportDTO.getVocaPatientExtends().stream().collect(Collectors.toMap(VocaPatientExtend::getIdPatient, Function.identity(), (key1, key2) -> key2));
            Map<Integer, VocaPatientFeeItem> vpfiMap = Maps.newHashMap();
            Map<Integer, VocaPatientExamItem> vpeiMap = Maps.newHashMap();
            Map<Integer, DictDepart> ddMap = Maps.newHashMap();
            Map<Integer, DictFeeItem> dfiMap = Maps.newHashMap();
            Map<Integer, DictExamItem> deiMap = Maps.newHashMap();
            Map<Integer, DictConclusion> dcMap = Maps.newHashMap();
            Map<Integer, DictFeeExam> dfeMap = patientExportDTO.getDictFeeExams().stream().collect(Collectors.toMap(DictFeeExam::getIdExamItem, Function.identity(), (key1, key2) -> key2));
            // 处理字典数据，不存在则插入
            patientExportDTO.getDictdeparts().stream().filter(dictDepart -> dictDepartMapper.selectByPrimaryKey(dictDepart.getIdDepart()) == null).forEach(dictDepart -> {
                Integer idDepartOld = dictDepart.getIdDepart();
                dictDepart.setIdDepart(null);
                dictDepartMapper.insertSelective(dictDepart);
                log.info("插入科室数据：{}", dictDepart);
                ddMap.put(idDepartOld, dictDepart);
            });
            patientExportDTO.getDictFeeItems().stream().filter(dictFeeItem -> dictFeeItemMapper.selectByPrimaryKey(dictFeeItem.getIdFeeItem()) == null).forEach(dictFeeItem -> {
                Integer idFeeItemOld = dictFeeItem.getIdFeeItem();
                dictFeeItem.setIdFeeItem(null);
                DictDepart dictDepart = ddMap.getOrDefault(dictFeeItem.getIdDepart(), new DictDepart());
                dictFeeItem.setIdDepart(dictDepart.getIdDepart());
                dictFeeItemMapper.insertSelective(dictFeeItem);
                log.info("插入收费项数据：{}", dictFeeItem);
                dfiMap.put(idFeeItemOld, dictFeeItem);
            });
            patientExportDTO.getDictExamItems().stream().filter(dictExamItem -> dictExamItemMapper.selectByPrimaryKey(dictExamItem.getIdExamItem()) == null).forEach(dictExamItem -> {
                Integer idExamItemOld = dictExamItem.getIdExamItem();
                dictExamItem.setIdExamItem(null);
                DictDepart dictDepart = ddMap.getOrDefault(dictExamItem.getIdDepart(), new DictDepart());
                dictExamItem.setIdDepart(dictDepart.getIdDepart());
                dictExamItemMapper.insertSelective(dictExamItem);
                log.info("插入检查项数据：{}", dictExamItem);
                deiMap.put(idExamItemOld, dictExamItem);
                DictFeeExam dictFeeExam = dfeMap.get(idExamItemOld);
                if (dictFeeExam != null) {
                    dictFeeExam.setIdExamItem(dictExamItem.getIdExamItem());
                    DictFeeItem dictFeeItem = dfiMap.getOrDefault(dictFeeExam.getIdFeeExam(), new DictFeeItem());
                    dictFeeExam.setIdFeeItem(dictFeeItem.getIdFeeItem());
                    dictFeeExam.setIdFeeExam(null);
                    dictFeeExamMapper.insertSelective(dictFeeExam);
                    log.info("插入收费项检查项关联：{}", dictFeeExam);
                }
            });
            patientExportDTO.getDictConclusions().stream().filter(dictConclusion -> dictConclusionMapper.selectByPrimaryKey(dictConclusion.getIdConclusion()) == null).forEach(dictConclusion -> {
                Integer idConclusionOld = dictConclusion.getIdConclusion();
                dictConclusion.setIdConclusion(null);
                dictConclusionMapper.insertSelective(dictConclusion);
                log.info("插入结论数据：{}", dictConclusion);
                dcMap.put(idConclusionOld, dictConclusion);

            });


            for (VocaPatient vocaPatient : vocaPatientList) {
                Integer idPatientOld = vocaPatient.getIdPatient();
                Example example = new Example(VocaPatient.class);
                example.createCriteria().andEqualTo("patientCode", vocaPatient.getPatientCode());
                vocapatientMapper.deleteByExample(example);
                vocaPatient.setIdPatient(null);
                vocapatientMapper.insertSelective(vocaPatient);
                Integer idPatient = vocaPatient.getIdPatient();
                VocaPatientExtend vocaPatientExtend = vpeMap.get(idPatientOld);
                // 插入vpe
                if (vocaPatientExtend != null){
                    Example vpeQuery = new Example(VocaPatientExtend.class);
                    vpeQuery.createCriteria().andEqualTo("idPatient", idPatientOld);
                    vocaPatientExtendMapper.deleteByExample(vpeQuery);
                    vocaPatientExtend.setIdPatient(idPatient);
                    vocaPatientExtend.setIdPatientExtend(null);
                    vocaPatientExtendMapper.insertSelective(vocaPatientExtend);
                }
                // 插入vpd
                List<VocaPatientDepart> vpdList = vpdGroup.get(idPatientOld);
                if (vpdList != null){
                    Example vpdQuery = new Example(VocaPatientDepart.class);
                    vpdQuery.createCriteria().andEqualTo("idPatient", idPatientOld);
                    vocaPatientDepartMapper.deleteByExample(vpdQuery);
                    for (VocaPatientDepart vpd : vpdList) {
                        vpd.setIdPatient(idPatient);
                        vpd.setIdPatientDepart(null);
                        DictDepart dictDepart = ddMap.get(vpd.getIdDepart());
                        if (dictDepart != null){
                            vpd.setIdDepart(dictDepart.getIdDepart());
                        }
                        vocaPatientDepartMapper.insertSelective(vpd);
                    }
                }
                // 插入vpfi
                List<VocaPatientFeeItem> vpfiList = vpfiGroup.get(idPatientOld);
                if (vpfiList != null){
                    Example vpfiQuery = new Example(VocaPatientFeeItem.class);
                    vpfiQuery.createCriteria().andEqualTo("idPatient", idPatientOld);
                    vocaPatientFeeItemMapper.deleteByExample(vpfiQuery);
                    for (VocaPatientFeeItem vpfi : vpfiList) {
                        vpfi.setIdPatient(idPatient);
                        vpfiMap.put(vpfi.getIdPatientFeeItem(), vpfi);
                        vpfi.setIdPatientFeeItem(null);
                        DictDepart dictDepart = ddMap.get(vpfi.getIdDepart());
                        if (dictDepart != null){
                            vpfi.setIdDepart(dictDepart.getIdDepart());
                        }
                        DictFeeItem dictFeeItem = dfiMap.get(vpfi.getIdFeeItem());
                        if (dictFeeItem != null){
                            vpfi.setIdFeeItem(dictFeeItem.getIdFeeItem());
                        }
                        vocaPatientFeeItemMapper.insertSelective(vpfi);
                    }
                }
                // 插入vpei
                List<VocaPatientExamItem> vpeiList = vpeiGroup.get(idPatientOld);
                if (vpeiList != null){
                    Example vpeiQuery = new Example(VocaPatientExamItem.class);
                    vpeiQuery.createCriteria().andEqualTo("idPatient", idPatientOld);
                    vocaPatientExamItemMapper.deleteByExample(vpeiQuery);
                    for (VocaPatientExamItem vpei : vpeiList) {
                        vpei.setIdPatient(idPatient);
                        vpeiMap.put(vpei.getIdPatientExamItem(), vpei);
                        vpei.setIdPatientExamItem(null);
                        DictDepart dictDepart = ddMap.get(vpei.getIdDepart());
                        if (dictDepart != null){
                            vpei.setIdDepart(dictDepart.getIdDepart());
                        }
                        VocaPatientFeeItem vocaPatientFeeItem = vpfiMap.get(vpei.getIdPatientFeeItem());
                        if (vocaPatientFeeItem != null){
                            vpei.setIdPatientFeeItem(vocaPatientFeeItem.getIdPatientFeeItem());
                        }
                        DictExamItem dictExamItem = deiMap.get(vpei.getIdExamItem());
                        if (dictExamItem != null){
                            vpei.setIdExamItem(dictExamItem.getIdExamItem());
                        }
                        vocaPatientExamItemMapper.insertSelective(vpei);
                    }
                }
                // 插入vpc
                List<Vocapatientconclusion> vpcList = vpcGroup.get(idPatientOld);
                if (vpcList != null){
                    Example vpcQuery = new Example(Vocapatientconclusion.class);
                    vpcQuery.createCriteria().andEqualTo("idPatient", idPatientOld);
                    vocapatientconclusionMapper.deleteByExample(vpcQuery);
                    for (Vocapatientconclusion vpc : vpcList) {
                        vpc.setIdPatient(idPatient);
                        vpc.setIdPatientconclusion(null);
                        DictDepart dictDepart = ddMap.get(vpc.getIdDepart());
                        if (dictDepart != null){
                            vpc.setIdDepart(dictDepart.getIdDepart());
                        }
                        VocaPatientExamItem vocaPatientExamItem = vpeiMap.get(vpc.getIdPatientexamitem());
                        if (vocaPatientExamItem != null){
                            vpc.setIdPatientexamitem(vocaPatientExamItem.getIdPatientExamItem());
                        }
                        vocapatientconclusionMapper.insertSelective(vpc);
                        DictConclusion dictConclusion = dcMap.get(vpc.getIdConclusion());
                        if (dictConclusion != null){
                            vpc.setIdConclusion(dictConclusion.getIdConclusion());
                        }
                    }
                }
            }
        }catch (Exception e){
            log.info("",e);
        }
    }
}
