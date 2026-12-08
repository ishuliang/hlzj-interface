package com.hjk.init.hems.hemsinterface.service.common.ocr;

import com.hjk.init.hems.hemsinterface.domain.bo.DeptInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ExamItemCheckUrl;
import com.hjk.init.hems.hemsinterface.domain.bo.FeeItemInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrExtractionRule;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrTaskContext;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class OcrPromptTargetRuleSanitizationTest {

    @Test
    public void targetRulesShouldExposeSampleResultValuesToModelForNewProjects() {
        OcrPromptBuilder builder = new OcrPromptBuilder();
        String prompt = builder.build(context());
        String targetRulesJson = extractTargetRulesJson(prompt);

        assertTrue(targetRulesJson.contains("T值"));
        assertTrue(targetRulesJson.contains("expectedResult"));
        assertTrue(targetRulesJson.contains("resultText"));
        assertTrue(targetRulesJson.contains("summaryText"));
        assertTrue(targetRulesJson.contains("-1.7"));
        assertTrue(targetRulesJson.contains("骨量减少"));
    }

    @Test
    public void targetRulesShouldExposeHemodynamicsSummaryExamplesToModel() {
        OcrPromptBuilder builder = new OcrPromptBuilder();
        String prompt = builder.build(hemodynamicsContext());
        String targetRulesJson = extractTargetRulesJson(prompt);

        assertTrue(targetRulesJson.contains("右侧baPWV"));
        assertTrue(targetRulesJson.contains("左侧ABI"));
        assertTrue(targetRulesJson.contains("与健康的47岁男性相比标准范围内"));
        assertTrue(targetRulesJson.contains("本次检查结果在正常范围内"));
    }

    @Test
    public void targetRulesShouldExposeGiPageDiscriminationExamplesToModel() {
        OcrPromptBuilder builder = new OcrPromptBuilder();
        String prompt = builder.build(giContext());
        String targetRulesJson = extractTargetRulesJson(prompt);

        assertTrue(targetRulesJson.contains("无痛胃肠镜诊断"));
        assertTrue(targetRulesJson.contains("电子胃十二指肠镜检查"));
        assertTrue(targetRulesJson.contains("非活动性胃炎"));
        assertTrue(targetRulesJson.contains("电子结肠镜检查"));
        assertTrue(targetRulesJson.contains("回盲部"));
        assertTrue(targetRulesJson.contains("病理诊断"));
        assertTrue(targetRulesJson.contains("胃窦1块"));
        assertTrue(targetRulesJson.contains("胃窦"));
        assertTrue(targetRulesJson.contains("慢性炎症±；萎缩+"));
    }

    @Test
    public void promptShouldConstrainExtractionToTargetRuleOnly() {
        OcrPromptBuilder builder = new OcrPromptBuilder();
        String prompt = builder.build(context());

        assertTrue(prompt.contains("不得顺带提取同页其它指标"));
        assertTrue(prompt.contains("diagnosisText 仅在 targetRules.category 明确包含“诊断描述”且图片中存在独立的长段诊断描述时填写"));
        assertTrue(prompt.contains("例如目标为 T值 时，不得提取 SOS结果、Z值"));
        assertTrue(prompt.contains("若备注含有阈值表达"));
        assertTrue(prompt.contains("必须连同后续结论完整保留"));
        assertTrue(prompt.contains("不得把指标释义、括号说明、参考解释写入 diagnosisText"));
        assertTrue(prompt.contains("提取对应结果框下方的短结论"));
        assertTrue(prompt.contains("风险度、趋势图、下次检查预定日、血压、心率"));
        assertTrue(prompt.contains("matched=false 时必须填写 summaryMerge.reason"));
        assertTrue(prompt.contains("若 targetRules.examItemName 为“胃窦”“胃体”“胃角”等部位名称"));
        assertTrue(prompt.contains("症状名+结果值"));
        assertTrue(prompt.contains("病理报告中的“病理诊断”是强制提取字段"));
        assertTrue(prompt.contains("禁止 KEEP 或留空"));
        assertTrue(prompt.contains("不得因为已提取胃窦/胃体/胃角表格细项就省略病理诊断"));
        assertTrue(prompt.contains("对于无痛胃肠镜诊断，胃镜页和结肠镜页统一按同一个检查项处理"));
    }

    private OcrTaskContext context() {
        DeptInfoRequest deptInfo = new DeptInfoRequest();
        deptInfo.setDeptName("健康管理中心");
        deptInfo.setDeptCode("OCR_TEST_DEPT");

        FeeItemInfoRequest feeItemInfo = new FeeItemInfoRequest();
        feeItemInfo.setFeeItemName("骨密度（新）");
        feeItemInfo.setFeeItemCode("OCR_TEST_FEE_ITEM");

        ExamItemCheckUrl image = new ExamItemCheckUrl();
        image.setExamCheckFileName("9605443154_GNK102535.jpg");
        image.setExamCheckFileUrl("/usr/local/helianHome/staticfiles/wj/TJ_REPORT/体检图片/9605443154_GNK102535.jpg");

        OcrTaskContext context = new OcrTaskContext();
        context.setPatientCode("924");
        context.setDeptInfo(deptInfo);
        context.setFeeItemInfo(feeItemInfo);
        context.setImage(image);
        context.setCandidateRules(Collections.singletonList(rule()));
        return context;
    }

    private OcrExtractionRule rule() {
        OcrExtractionRule rule = new OcrExtractionRule();
        rule.setImageName("骨密度检测");
        rule.setExamItemName("T值");
        rule.setCategory("检查结论/检查结果");
        rule.setSummaryText("骨量减少，请注意预防。");
        rule.setResultText("-1.7");
        rule.setExpectedResult("-1.7");
        rule.setUnit("");
        rule.setReferenceRange("");
        return rule;
    }

    private OcrTaskContext hemodynamicsContext() {
        DeptInfoRequest deptInfo = new DeptInfoRequest();
        deptInfo.setDeptName("健康管理中心");
        deptInfo.setDeptCode("OCR_TEST_DEPT");

        FeeItemInfoRequest feeItemInfo = new FeeItemInfoRequest();
        feeItemInfo.setFeeItemName("血液动力学监测(新)");
        feeItemInfo.setFeeItemCode("OCR_TEST_HEMO");

        ExamItemCheckUrl image = new ExamItemCheckUrl();
        image.setExamCheckFileName("hemodynamics.jpg");
        image.setExamCheckFileUrl("/usr/local/helianHome/staticfiles/wj/TJ_REPORT/体检图片/hemodynamics.jpg");

        OcrTaskContext context = new OcrTaskContext();
        context.setPatientCode("925");
        context.setDeptInfo(deptInfo);
        context.setFeeItemInfo(feeItemInfo);
        context.setImage(image);
        context.setCandidateRules(Arrays.asList(hemodynamicsRule(), hemodynamicsAbiRule()));
        return context;
    }

    private OcrExtractionRule hemodynamicsRule() {
        OcrExtractionRule rule = new OcrExtractionRule();
        rule.setImageName("动脉血管健康状况评估");
        rule.setExamItemName("右侧baPWV");
        rule.setCategory("检查结果");
        rule.setSummaryText("与健康的47岁男性相比标准范围内；本次检查结果在正常范围内");
        rule.setResultText("1216");
        rule.setExpectedResult("1216");
        rule.setUnit("");
        rule.setReferenceRange("");
        return rule;
    }

    private OcrExtractionRule hemodynamicsAbiRule() {
        OcrExtractionRule rule = new OcrExtractionRule();
        rule.setImageName("动脉血管健康状况评估");
        rule.setExamItemName("左侧ABI");
        rule.setCategory("检查结果");
        rule.setSummaryText("与健康的47岁男性相比标准范围内；本次检查结果在正常范围内");
        rule.setResultText("1.02");
        rule.setExpectedResult("1.02");
        rule.setUnit("");
        rule.setReferenceRange("");
        return rule;
    }

    private OcrTaskContext giContext() {
        DeptInfoRequest deptInfo = new DeptInfoRequest();
        deptInfo.setDeptName("内窥镜室");
        deptInfo.setDeptCode("OCR_TEST_GI");

        FeeItemInfoRequest feeItemInfo = new FeeItemInfoRequest();
        feeItemInfo.setFeeItemName("无痛胃肠镜");
        feeItemInfo.setFeeItemCode("OCR_TEST_GI_FEE");

        ExamItemCheckUrl image = new ExamItemCheckUrl();
        image.setExamCheckFileName("gi.jpg");
        image.setExamCheckFileUrl("/usr/local/helianHome/staticfiles/wj/TJ_REPORT/体检图片/gi.jpg");

        OcrTaskContext context = new OcrTaskContext();
        context.setPatientCode("926");
        context.setDeptInfo(deptInfo);
        context.setFeeItemInfo(feeItemInfo);
        context.setImage(image);
        context.setCandidateRules(Arrays.asList(giColonoscopyRule(), giPathologyRule()));
        return context;
    }

    private OcrExtractionRule giColonoscopyRule() {
        OcrExtractionRule rule = new OcrExtractionRule();
        rule.setImageName("电子内镜检查报告单");
        rule.setExamItemName("无痛胃肠镜诊断");
        rule.setCategory("诊断/检查结果");
        rule.setSummaryText("电子胃十二指肠镜检查：非活动性胃炎；电子结肠镜检查：回盲部多发憩室，结肠、直肠未见异常。");
        rule.setResultText("非活动性胃炎");
        rule.setExpectedResult("非活动性胃炎");
        rule.setUnit("");
        rule.setReferenceRange("");
        return rule;
    }

    private OcrExtractionRule giPathologyRule() {
        OcrExtractionRule rule = new OcrExtractionRule();
        rule.setImageName("消化疾病研究所病理");
        rule.setExamItemName("胃窦");
        rule.setCategory("诊断/检查结果");
        rule.setSummaryText("活检部位：胃窦1块；病理诊断：慢性萎缩性胃窦炎。");
        rule.setResultText("慢性炎症±；萎缩+");
        rule.setExpectedResult("慢性炎症±；萎缩+");
        rule.setUnit("");
        rule.setReferenceRange("");
        return rule;
    }

    private String extractTargetRulesJson(String prompt) {
        String marker = "targetRules=";
        int start = prompt.indexOf(marker);
        int end = prompt.indexOf("\nresponseSchema=", start);
        return prompt.substring(start + marker.length(), end);
    }
}
