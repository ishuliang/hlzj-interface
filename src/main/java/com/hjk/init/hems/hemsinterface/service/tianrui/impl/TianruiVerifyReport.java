package com.hjk.init.hems.hemsinterface.service.tianrui.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.hjk.init.hems.hemsinterface.domain.dto.*;
import com.hjk.init.hems.hemsinterface.domain.tr.DictUser;
import com.hjk.init.hems.hemsinterface.domain.tr.PushReportCheckResult;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatient;
import com.hjk.init.hems.hemsinterface.domain.tr.Vocapatientconclusion;
import com.hjk.init.hems.hemsinterface.domain.vo.ReportStatusInfoVO;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictUserMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.PushReportCheckResultMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocapatientMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocapatientconclusionMapper;
import com.hjk.init.hems.hemsinterface.mapper.wj.ViewExamDataMapper;
import com.hjk.init.hems.hemsinterface.service.tianrui.AbstractVerifyReport;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName XiangYaVerifyReport.java
 * @Description 湘雅校验报告
 * @createTime 2024年09月03日 15:59:00
 */
@Component
@Slf4j
public class TianruiVerifyReport implements AbstractVerifyReport {

    @Resource
    private VocapatientconclusionMapper vocapatientconclusionMapper;
    @Resource
    private DictUserMapper dictUserMapper;
    @Resource
    private VocapatientMapper vocapatientMapper;
    @Resource
    private ViewExamDataMapper viewExamDataMapper;
    @Resource
    private PushReportCheckResultMapper pushReportCheckResultMapper;

    @Override
    public List<PushReportCheckResult> execute(Integer idPatient) {
        log.info("天瑞校验报告,报告id:{}", idPatient);

        VocaPatient vocaPatient = vocapatientMapper.selectByPrimaryKey(idPatient);

        // 查询报告是否已终审 如果终审跳过校验步骤
        ReportStatusInfoVO reportStatusInfoVO = viewExamDataMapper.selectReportStatus(vocaPatient.getPatientCode());
        if (null != reportStatusInfoVO && "1".equals(reportStatusInfoVO.getFinalCheckStatus())) {
            log.warn("报告：{}已终审",vocaPatient.getPatientCode());
            return Arrays.asList();
        }

        // 获取主检报告信息
        VerifyReportDTO generalReport = getGeneralReport(idPatient);

        // 获取体软报告信息
        VerifyReportDTO physicalReport = getPhysicalReport(idPatient);

        // 校验报告信息
        List<PushReportCheckResult> pushReportCheckResults = doVerify(generalReport, physicalReport, vocaPatient.getPatientCode());
        log.info("校验结果:{}", pushReportCheckResults);
        if (CollUtil.isNotEmpty(pushReportCheckResults)) {
            int i = pushReportCheckResultMapper.insertList(pushReportCheckResults);
            log.info("插入校验结果数量:{}", i);
        }
        return pushReportCheckResults;
    }

    private VerifyReportDTO getPhysicalReport(Integer idPatient) {

        VerifyReportDTO verifyReportDTO = new VerifyReportDTO();

        VocaPatient vocaPatient = vocapatientMapper.selectByPrimaryKey(idPatient);

        // 查询报告信息
        TrReportInfoDTO trReportInfoDTO = viewExamDataMapper.selectExamDataByPatientCode(vocaPatient.getPatientCode());
        if (null == trReportInfoDTO) {
            log.error("体软报告信息为空");
            return verifyReportDTO;
        }

        verifyReportDTO.setFirstInspectionTime(trReportInfoDTO.getFirstCheckTime());
        verifyReportDTO.setState(trReportInfoDTO.getFinalCheckState());

        List<String> tianRuiPatientCodes = CollUtil.newArrayList(vocaPatient.getPatientCode());

        // 查询结论建议数据
            List<ConclusionAndSuggest> conclusionAndSuggestList = viewExamDataMapper.selectConclusionAndSuggestByPatientCodes(tianRuiPatientCodes);
        // 查询健康指导
        List<HealthGuidance> healthGuidanceList = viewExamDataMapper.selectHealthGuidanceByPatientCodes(tianRuiPatientCodes);

        Map<String, HealthGuidance> healthGuidanceMap = new HashMap<>();
        if (CollUtil.isNotEmpty(healthGuidanceList)) {
            healthGuidanceMap = healthGuidanceList.stream().collect(Collectors.toMap(HealthGuidance::getDiseaseName, Function.identity()));
        }

        Map<String, HealthGuidance> finalHealthGuidanceMap = healthGuidanceMap;
        List<VerifyConclusionDTO> verifyConclusionDTOList = conclusionAndSuggestList.stream().map(conclusionAndSuggest -> {
            VerifyConclusionDTO verifyConclusionDTO = new VerifyConclusionDTO();
            verifyConclusionDTO.setConclusionName(conclusionAndSuggest.getConclusionName());
            verifyConclusionDTO.setConclusionOrder(String.valueOf(conclusionAndSuggest.getConclusionOrder()));
            HealthGuidance healthGuidance = finalHealthGuidanceMap.get(conclusionAndSuggest.getConclusionName());
            if (null != healthGuidance) {
                verifyConclusionDTO.setDiseaseExplain(healthGuidance.getGuidance());
            }
            String suggest = StrUtil.isBlank(conclusionAndSuggest.getSuggest()) ? "" : conclusionAndSuggest.getSuggest().replaceAll("\\s+", "");
            verifyConclusionDTO.setSuggest(suggest);
            return verifyConclusionDTO;
        }).collect(Collectors.toList());

        verifyReportDTO.setConclusions(verifyConclusionDTOList);

        return verifyReportDTO;
    }

    public static void main(String[] args) {
        String s = "胃窦溃疡（A1）\n" +
                "胃角黏膜改变性质待定\n" +
                "萎缩性胃炎（C1）？伴糜烂\n" +
                "反流性食管炎（LA-A级）\n" +
                "十二指肠球炎\n" +
                "胃镜病理切片结论：（胃角、胃窦）浅表胃粘膜慢性活动性炎，有糜烂。\n" +
                "免疫组化：（1号及2号蜡块）HP（+）。\n" +
                "备注：慢性炎（++），活动性炎（+），萎缩（-），肠化（-）\n" +
                "升结肠LST\n" +
                "大肠多发息肉\n" +
                "直肠粘膜炎性改变";
        String replace = s.replace("\n", "");
        System.out.println(replace);
    }
    private List<PushReportCheckResult> doVerify(VerifyReportDTO generalReport, VerifyReportDTO physicalReport,String patientCode) {
        // 校验报告信息
        List<PushReportCheckResult> pushReportCheckResultList = CollUtil.newArrayList();

        try {
            List<VerifyConclusionDTO> generalReportVerifyConclusionDTOList = generalReport.getConclusions();
            List<VerifyConclusionDTO> physicalReportVerifyConclusionDTOList = physicalReport.getConclusions();

            if (CollUtil.isEmpty(generalReportVerifyConclusionDTOList) || CollUtil.isEmpty(physicalReportVerifyConclusionDTOList)) {
                log.error("校验结论为空,generalReportVerifyConclusionDTOList:{},physicalReportVerifyConclusionDTOList:{}", generalReportVerifyConclusionDTOList, physicalReportVerifyConclusionDTOList);
                throw new RuntimeException("校验结论为空");
            }

            Map<String, VerifyConclusionDTO> physicalReportVerifyConclusionDTOMap = physicalReportVerifyConclusionDTOList.stream().collect(Collectors.toMap(VerifyConclusionDTO::getConclusionName, Function.identity()));


            // 校验结论数量是否一致
            if (generalReportVerifyConclusionDTOList.size() != physicalReportVerifyConclusionDTOList.size()) {
                log.error("校验结论数量不一致");
                PushReportCheckResult checkResult = PushReportCheckResult.builder().datatype("结论数量")
                        .mainCheckReportData(generalReportVerifyConclusionDTOList.size() + "")
                        .physicalExamReportData(physicalReportVerifyConclusionDTOList.size() + "")
                        .patientCode(patientCode)
                        .checkResult("结论数量不一致")
                        .checkStatus("校验不通过")
                        .build();
                pushReportCheckResultList.add(checkResult);
            }

            for (VerifyConclusionDTO verifyConclusionDTO : generalReportVerifyConclusionDTOList) {
                // 校验结论名称是否一致
                String conclusionName = verifyConclusionDTO.getConclusionName();
                if (StrUtil.isNotBlank(verifyConclusionDTO.getConclusionName()) && verifyConclusionDTO.getConclusionName().contains("\n")) {
                    conclusionName = conclusionName.replace("\n","");
                }
                if (StrUtil.isNotBlank(verifyConclusionDTO.getConclusionName()) && verifyConclusionDTO.getConclusionName().contains("\r")) {
                    conclusionName = conclusionName.replace("\r","");
                }
                VerifyConclusionDTO  physicalVerifyConclusionDTO = physicalReportVerifyConclusionDTOMap.get(conclusionName);

                // 尝试遍历所有体软结论
                if (null == physicalVerifyConclusionDTO) {
                    for (VerifyConclusionDTO physicalReportVerifyConclusionDTO : physicalReportVerifyConclusionDTOList) {

                        if (StrUtil.isBlank(physicalReportVerifyConclusionDTO.getConclusionName())) {
                            continue;
                        }
                        String physicalOConclusionName = physicalReportVerifyConclusionDTO.getConclusionName().trim();
                        conclusionName = conclusionName.trim();

                        // 进行分号处理
                        if (physicalOConclusionName.contains(";")) {
                            physicalOConclusionName = physicalOConclusionName.replace(";", "");
                        }
                        if (conclusionName.contains(";")) {
                            conclusionName = conclusionName.replace(";", "");
                            log.info("结论名称包含分号,替换后:{}",conclusionName);
                        }
                        if (conclusionName.equals(physicalOConclusionName)) {
                            physicalVerifyConclusionDTO = physicalReportVerifyConclusionDTO;
                            break;
                        }
                    }
                }

                if (null == physicalVerifyConclusionDTO) {
                    log.error("校验结论名称不一致");
                    PushReportCheckResult checkResult = PushReportCheckResult.builder().datatype("结论名称")
                            .mainCheckReportData(conclusionName)
                            .physicalExamReportData("")
                            .patientCode(patientCode)
                            .checkResult("结论名称不一致")
                            .checkStatus("校验不通过")
                            .build();
                    pushReportCheckResultList.add(checkResult);
                    continue;
                }

                // 校验结论顺序是否一致
                if (!verifyConclusionDTO.getConclusionOrder().equals(physicalVerifyConclusionDTO.getConclusionOrder())) {
                    log.error("校验结论顺序不一致");
                    PushReportCheckResult checkResult = PushReportCheckResult.builder().datatype("结论顺序")
                            .mainCheckReportData(verifyConclusionDTO.getConclusionName()+":"+verifyConclusionDTO.getConclusionOrder())
                            .physicalExamReportData(physicalVerifyConclusionDTO.getConclusionName()+":"+physicalVerifyConclusionDTO.getConclusionOrder())
                            .patientCode(patientCode)
                            .checkResult("结论顺序不一致")
                            .checkStatus("校验不通过")
                            .build();
                    pushReportCheckResultList.add(checkResult);
                    continue;
                }

                // 校验结论建议是否一致
                if (StrUtil.isNotBlank(verifyConclusionDTO.getSuggest()) && !verifyConclusionDTO.getSuggest().equals(physicalVerifyConclusionDTO.getDiseaseExplain())) {
                    log.error("校验结论建议不一致");
                    PushReportCheckResult checkResult = PushReportCheckResult.builder().datatype("结论建议")
                            .mainCheckReportData(verifyConclusionDTO.getSuggest())
                            .physicalExamReportData(physicalVerifyConclusionDTO.getDiseaseExplain())
                            .patientCode(patientCode)
                            .checkResult("结论建议不一致")
                            .checkStatus("校验不通过")
                            .build();
                    pushReportCheckResultList.add(checkResult);
                    continue;
                }

                // 疾病解释校验是否一致,可允許体软为空
   /*             if (StrUtil.isNotBlank(verifyConclusionDTO.getDiseaseExplain())
                        && StrUtil.isNotBlank(physicalVerifyConclusionDTO.getDiseaseExplain())
                        && !verifyConclusionDTO.getDiseaseExplain().equals(physicalVerifyConclusionDTO.getDiseaseExplain())
                ) {
                    log.error("校验疾病解释不一致");
                    PushReportCheckResult checkResult = PushReportCheckResult.builder().datatype("疾病解释")
                            .mainCheckReportData(verifyConclusionDTO.getDiseaseExplain())
                            .physicalExamReportData(physicalVerifyConclusionDTO.getDiseaseExplain())
                            .patientCode(patientCode)
                            .checkResult("疾病解释不一致")
                            .checkStatus("校验不通过")
                            .build();
                    pushReportCheckResultList.add(checkResult);
                    continue;
                }*/
            }
        } catch (Exception e) {
            e.printStackTrace();
            log.error("校验结论异常");
        }

        return pushReportCheckResultList;
    }

    /**
     * 获取体软待验证报告信息
     * @param idPatient
     * @return
     */
    private VerifyReportDTO getGeneralReport(Integer idPatient) {
        //获取主检报告信息

        // 获取患者信息
        VocaPatient vocaPatient = vocapatientMapper.selectByPrimaryKey(idPatient);
        if (vocaPatient == null) {
            throw new RuntimeException("患者不存在");
        }

        // 查询用户字典信息
        DictUser dictUser = dictUserMapper.selectByPrimaryKey(vocaPatient.getIdFinalExam());

        Example example = new Example(Vocapatientconclusion.class);
        example.createCriteria().andEqualTo("idPatient", idPatient)
                .andEqualTo("isState", 1)
                .andIn("isMerge", CollUtil.newArrayList(0, 1))
                .andEqualTo("deleted", 0);
        List<Vocapatientconclusion> vocapatientconclusions = vocapatientconclusionMapper.selectByExample(example);

        VerifyReportDTO verifyReportDTO = new VerifyReportDTO();
        if (null != dictUser) {
            verifyReportDTO.setFirstInspectionDoctorId(dictUser.getThirdIdUser());
        }
        verifyReportDTO.setFirstInspectionTime(vocaPatient.getFinalExamTime());
        verifyReportDTO.setState(1L);

        List<VerifyConclusionDTO> verifyConclusionDTOList = vocapatientconclusions.stream().map(vocapatientconclusion -> {
            VerifyConclusionDTO verifyConclusionDTO = new VerifyConclusionDTO();
            verifyConclusionDTO.setConclusionName(vocapatientconclusion.getConclusionName());
            verifyConclusionDTO.setConclusionOrder(vocapatientconclusion.getDisplayOrder());
            // verifyConclusionDTO.setDiseaseExplain();
            verifyConclusionDTO.setIsMerge(vocapatientconclusion.getIsMerge());
            verifyConclusionDTO.setPatientConclusionId(vocapatientconclusion.getIdPatientconclusion().toString());
            verifyConclusionDTO.setPPatientConclusionId(String.valueOf(vocapatientconclusion.getIdConclusionmerge()));
            String conclusionBasis = StrUtil.isBlank(vocapatientconclusion.getConclusionBasis()) ? "": "  " + vocapatientconclusion.getConclusionBasis();
            String analysis = StrUtil.isBlank(vocapatientconclusion.getAnalysis()) ? "" : "    " + vocapatientconclusion.getAnalysis();
            String suggest = StrUtil.isBlank(vocapatientconclusion.getSuggest()) ? "" : "    " + vocapatientconclusion.getSuggest();
            String str = conclusionBasis + analysis + suggest;
            verifyConclusionDTO.setSuggest(str.replaceAll("\\s+", ""));
            return verifyConclusionDTO;
        }).collect(Collectors.toList());
        verifyReportDTO.setConclusions(verifyConclusionDTOList);


        return verifyReportDTO;
    }
}
