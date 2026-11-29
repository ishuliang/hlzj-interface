package com.hjk.init.hems.hemsinterface.service.common.ocr;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.hjk.init.hems.hemsinterface.domain.bo.DeptInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ExamItemCheckUrl;
import com.hjk.init.hems.hemsinterface.domain.bo.FeeItemInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrExtractionRule;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrTaskContext;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

public class OcrPromptBuilderTest {

    private final OcrPromptBuilder builder = new OcrPromptBuilder();

    @Test
    public void buildIncludesBusinessContextRulesAndJsonContract() {
        String prompt = builder.build(context());

        assertThat(prompt)
                .contains("科室")
                .contains("收费项")
                .contains("当前收费项小结")
                .contains("检查项/候选规则")
                .contains("patientCode")
                .contains("P20260603001")
                .contains("deptName")
                .contains("超声科")
                .contains("deptCode")
                .contains("US")
                .contains("deptSummary")
                .contains("当前小结：脂肪肝待复查")
                .contains("feeItemName")
                .contains("肝脏瞬时弹性硬度值及脂肪变检测")
                .contains("feeItemCode")
                .contains("LIVER-ELASTIC")
                .contains("feeItemSummary")
                .contains("收费项原小结：脂肪肝待复查")
                .contains("candidateRules")
                .contains("targetRules")
                .contains("CAP值")
                .contains("E值")
                .contains("只返回JSON")
                .contains("summaryMerge")
                .contains("matched")
                .contains("examItems");
    }

    @Test
    public void buildIncludesOcrSafetyAndExtractionInstructions() {
        String prompt = builder.build(context());

        assertThat(prompt)
                .contains("图片语义匹配")
                .contains("当前业务检查项已经由系统命中")
                .contains("只允许抽取 targetRules 中列出的目标")
                .contains("必须返回 matched=false")
                .contains("不得编造图片中不存在的值")
                .contains("不确定时 matched=false")
                .contains("summaryMerge.action 只能是 KEEP、APPEND、REPLACE")
                .contains("保留中文医学原文")
                .contains("resultValue")
                .contains("diagnosisText")
                .contains("报告类型判断允许同义归并")
                .contains("无痛胃肠镜")
                .contains("超声弹性成像定量检测")
                .contains("血液动力学监测(新)早期动脉硬化检测")
                .contains("BRCA1和BRCA2基因检测（拓展）")
                .contains("summaryMerge")
                .contains("血管硬度(baPWV)区域下方的结论")
                .contains("下肢血管堵塞状况(ABI)区域下方的结论")
                .contains("使用中文分号“；”连接")
                .contains("也请同步写入对应 examItems 的 diagnosisText")
                .contains("若 targetRules.examItemName 为“胃窦”“胃体”“胃角”等部位名称")
                .contains("症状名+结果值")
                .contains("病理报告中的“病理诊断”是强制提取字段")
                .contains("禁止 KEEP 或留空")
                .contains("推荐格式为“病理诊断：xxx”")
                .contains("不得因为已提取胃窦/胃体/胃角表格细项就省略病理诊断")
                .contains("对于无痛胃肠镜诊断，胃镜页和结肠镜页统一按同一个检查项处理")
                .contains("优先提取“镜下诊断”的主结论")
                .contains("当页面标题为“BRCA1/BRCA2基因检测结果”")
                .contains("若段落中提到 RAD51C、ELAC2、KIT、MUTYH、PTCH1")
                .contains("只能写入 summaryMerge")
                .contains("matched=false 时必须填写 summaryMerge.reason");
    }

    @Test
    public void buildUsesJsonBusinessContextToPreserveSpecialCharacters() {
        OcrTaskContext context = context();
        context.getDeptInfo().setSummary("已有小结包含\"双引号\"\n第二行=异常");
        context.getFeeItemInfo().setSummary("收费项已有小结包含\"双引号\"\n第二行=异常");

        String prompt = builder.build(context);
        JSONObject businessContext = JSON.parseObject(extractBusinessContextJson(prompt));

        assertThat(businessContext.getString("deptSummary"))
                .isEqualTo("已有小结包含\"双引号\"\n第二行=异常");
        assertThat(businessContext.getString("feeItemSummary"))
                .isEqualTo("收费项已有小结包含\"双引号\"\n第二行=异常");
        assertThat(businessContext.getString("imageName")).isEqualTo("liver-report.jpg");
        assertThat(JSON.parseArray(extractTargetRulesJson(prompt))).hasSize(2);
    }

    @Test
    public void promptBuilderSourceShouldUseStringTemplateWithPercentPlaceholders() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrPromptBuilder.java")),
                StandardCharsets.UTF_8);

        assertThat(source).contains("OCR_EXTRACTION_PROMPT_TEMPLATE");
        assertThat(source).contains("%s");
        assertThat(source).doesNotContain("new StringBuilder()");
    }

    @Test
    public void buildDoesNotLeakPersonalIdentityOrSecrets() {
        String prompt = builder.build(context());

        assertThat(prompt)
                .doesNotContain("张三")
                .doesNotContain("110101199001011234")
                .doesNotContain("13800138000")
                .doesNotContain("sk-test-secret")
                .doesNotContain("王医生");
    }

    @Test
    public void buildHandlesNullContextWithoutNpe() {
        String prompt = builder.build(null);

        assertThat(prompt)
                .contains("只返回JSON")
                .contains("candidateRules")
                .contains("summaryMerge");
    }

    private OcrTaskContext context() {
        DeptInfoRequest deptInfo = new DeptInfoRequest();
        deptInfo.setDeptName("超声科");
        deptInfo.setDeptCode("US");
        deptInfo.setSummary("当前小结：脂肪肝待复查");
        deptInfo.setDeptOperatorName("王医生");
        deptInfo.setMedicalHistory("姓名：张三，身份证：110101199001011234，手机号：13800138000");

        FeeItemInfoRequest feeItemInfo = new FeeItemInfoRequest();
        feeItemInfo.setFeeItemName("肝脏瞬时弹性硬度值及脂肪变检测");
        feeItemInfo.setFeeItemCode("LIVER-ELASTIC");
        feeItemInfo.setSummary("收费项原小结：脂肪肝待复查");
        feeItemInfo.setDescribe("API key: sk-test-secret");
        feeItemInfo.setCheckDoctorName("王医生");

        OcrTaskContext context = new OcrTaskContext();
        context.setPatientCode("P20260603001");
        context.setDeptInfo(deptInfo);
        context.setFeeItemInfo(feeItemInfo);
        context.setImage(image());
        context.setCandidateRules(Arrays.asList(
                rule("CAP值", "检查结果", "247", "dB/m"),
                rule("E值", "检查结果", "5.8", "kPa")
        ));
        return context;
    }

    private OcrExtractionRule rule(String examItemName, String category, String expectedResult, String unit) {
        OcrExtractionRule rule = new OcrExtractionRule();
        rule.setImageName("肝脏瞬时弹性硬度值及脂肪变检测");
        rule.setExamItemName(examItemName);
        rule.setCategory(category);
        rule.setExpectedResult(expectedResult);
        rule.setUnit(unit);
        return rule;
    }

    private ExamItemCheckUrl image() {
        ExamItemCheckUrl image = new ExamItemCheckUrl();
        image.setExamCheckFileName("liver-report.jpg");
        image.setExamCheckFileUrl("http://example.com/liver-report.jpg");
        return image;
    }

    private String extractBusinessContextJson(String prompt) {
        String marker = "businessContext=";
        int start = prompt.indexOf(marker);
        assertThat(start).isGreaterThanOrEqualTo(0);
        int end = prompt.indexOf("\n\n", start);
        assertThat(end).isGreaterThan(start);
        return prompt.substring(start + marker.length(), end);
    }

    private String extractTargetRulesJson(String prompt) {
        String marker = "targetRules=";
        int start = prompt.indexOf(marker);
        assertThat(start).isGreaterThanOrEqualTo(0);
        int end = prompt.indexOf("\nresponseSchema=", start);
        assertThat(end).isGreaterThan(start);
        return prompt.substring(start + marker.length(), end);
    }
}
