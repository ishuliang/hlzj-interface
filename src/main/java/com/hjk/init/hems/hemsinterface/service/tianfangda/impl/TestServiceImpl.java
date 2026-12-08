package com.hjk.init.hems.hemsinterface.service.tianfangda.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.io.FileUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.TypeReference;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.hjk.init.hems.hemsinterface.domain.bo.ApiResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.ThirdApiResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.ThirdConstant;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.TianfangdaApiProperties;
import com.hjk.init.hems.hemsinterface.domain.dto.PatientExportDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.VerifyReportDTO;
import com.hjk.init.hems.hemsinterface.domain.tr.*;
import com.hjk.init.hems.hemsinterface.mapper.tr.*;
import com.hjk.init.hems.hemsinterface.service.tianfangda.TestService;
import com.hjk.init.hems.hemsinterface.util.HttpRequestUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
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
@Service("tianfangdaTestService")
public class TestServiceImpl implements TestService {
    @Resource
    private HttpRequestUtil httpRequestUtil;
    @Resource
    private TianfangdaApiProperties tianfangdaApiProperties;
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
    @Override
    public ApiResponse reportData(String patientCode) {
        Map<String, String> map = Maps.newHashMap();
        map.put("patientCode", patientCode);
        ThirdApiResponse<VerifyReportDTO> response = null;
        try {
            String url = tianfangdaApiProperties.getApiHost() +  ThirdConstant.API_DANGER_VALUE;
            response = httpRequestUtil.sendPost(url, map, new TypeReference<ThirdApiResponse<VerifyReportDTO>>(){}, "主检系统读取报告信息", tianfangdaApiProperties.isIgnoreSslVerify());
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
