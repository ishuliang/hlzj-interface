package com.hjk.init.hems.hemsinterface.service.common.ocr;

import com.hjk.init.hems.hemsinterface.domain.bo.DeptInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ExamItemCheckUrl;
import com.hjk.init.hems.hemsinterface.domain.bo.ExamItemInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.FeeItemInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrExtractionRule;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrModelRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrModelResult;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrTaskContext;
import com.hjk.init.hems.hemsinterface.service.common.ocr.impl.MultimodalModelClientImpl;
import org.junit.Assume;
import org.junit.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 无痛胃肠镜真实模型集成测试，默认跳过。
 *
 * <p>运行示例：</p>
 * <pre>
 * mvn test -Dtest=OcrPainlessGastroscopyLiveModelIntegrationTest \
 *   -Dhems.ocr.live-model-test=true \
 *   -Dhems.ocr.model-url=http://172.28.18.248:3000/v1/chat/completions \
 *   -DOCR_MODEL_API_KEY=xxx
 * </pre>
 */
public class OcrPainlessGastroscopyLiveModelIntegrationTest {

    @Test
    public void liveModelShouldExtractPainlessGastroscopyImagesAndPrependPathologyResults() throws Exception {
        Assume.assumeTrue("set -Dhems.ocr.live-model-test=true to run live OCR model integration test",
                Boolean.parseBoolean(System.getProperty("hems.ocr.live-model-test", "false")));

        String modelUrl = System.getProperty("hems.ocr.model-url", "http://172.28.18.248:3000/v1/chat/completions");
        String apiKey = firstNotBlank(System.getProperty("OCR_MODEL_API_KEY"), System.getenv("OCR_MODEL_API_KEY"));
        Assume.assumeTrue("OCR model url is required", isNotBlank(modelUrl));
        Assume.assumeTrue("OCR model api key is required, set -DOCR_MODEL_API_KEY or env OCR_MODEL_API_KEY", isNotBlank(apiKey));

        DeptInfoRequest deptInfo = painlessGastroscopyDept();
        FeeItemInfoRequest feeItemInfo = deptInfo.getFeeItemInfos().get(0);
        MultimodalModelClientImpl client = liveClient(modelUrl, apiKey);
        OcrResultMerger merger = new OcrResultMerger();

        OcrModelResult gastroscopy = callLiveModel(client, "胃镜页.jpeg", deptInfo, feeItemInfo);
        mergeIfMatched(merger, deptInfo, feeItemInfo, gastroscopy);

        OcrModelResult colonoscopy = callLiveModel(client, "肠镜页.jpeg", deptInfo, feeItemInfo);
        mergeIfMatched(merger, deptInfo, feeItemInfo, colonoscopy);

        OcrModelResult pathology = callLiveModel(client, "病理页.jpeg", deptInfo, feeItemInfo);
        assertThat(pathology.getMatched()).isTrue();
        assertThat(pathology.getConfidence()).isGreaterThanOrEqualTo(0.75D);
        assertThat(merger.merge(deptInfo, feeItemInfo, pathology)).isTrue();

        assertThat(feeItemInfo.getSummary())
                .startsWith("胃窦：")
                .contains("慢性")
                .contains("病理诊断")
                .contains("慢性非萎缩性胃窦炎");
        assertThat(feeItemInfo.getExamItemInfos().get(0).getExamItemValue())
                .contains("胃窦：")
                .contains("病理诊断");
        if (Boolean.TRUE.equals(gastroscopy.getMatched())) {
            assertThat(feeItemInfo.getSummary()).contains("非活动性胃炎");
        }
        if (Boolean.TRUE.equals(colonoscopy.getMatched())) {
            assertThat(feeItemInfo.getSummary()).contains("结肠").contains("直肠").contains("未见异常");
        }
    }

    private OcrModelResult callLiveModel(MultimodalModelClientImpl client, String imageName,
                                         DeptInfoRequest deptInfo, FeeItemInfoRequest feeItemInfo) throws IOException {
        OcrTaskContext context = new OcrTaskContext();
        context.setPatientCode("LIVE_GI_TEST");
        context.setDeptInfo(deptInfo);
        context.setFeeItemInfo(feeItemInfo);
        context.setImage(image(imageName));
        context.setCandidateRules(painlessGastroscopyRules());

        OcrModelRequest request = new OcrModelRequest();
        request.setPrompt(new OcrPromptBuilder().build(context));
        request.setImageUrl(classpathImageDataUrl("ocr/" + imageName));
        request.setModelName(System.getProperty("hems.ocr.model-name", "Qwen/Qwen3.5-27B-3"));
        request.setMaxTokens(Integer.parseInt(System.getProperty("hems.ocr.max-tokens", "2048")));
        return client.extract(request);
    }

    private void mergeIfMatched(OcrResultMerger merger, DeptInfoRequest deptInfo, FeeItemInfoRequest feeItemInfo,
                                OcrModelResult result) {
        if (Boolean.TRUE.equals(result.getMatched())) {
            merger.merge(deptInfo, feeItemInfo, result);
        }
    }

    private ExamItemCheckUrl image(String imageName) {
        ExamItemCheckUrl image = new ExamItemCheckUrl();
        image.setExamCheckFileName(imageName);
        image.setExamCheckFileUrl("classpath:ocr/" + imageName);
        image.setExamCheckFileType("4");
        return image;
    }

    private MultimodalModelClientImpl liveClient(String modelUrl, String apiKey) {
        MultimodalModelClientImpl client = new MultimodalModelClientImpl();
        ReflectionTestUtils.setField(client, "modelUrl", modelUrl);
        ReflectionTestUtils.setField(client, "apiKey", apiKey);
        ReflectionTestUtils.setField(client, "timeoutMs", Integer.parseInt(System.getProperty("hems.ocr.timeout-ms", "60000")));
        return client;
    }

    private DeptInfoRequest painlessGastroscopyDept() {
        ExamItemInfoRequest examItem = new ExamItemInfoRequest();
        examItem.setExamItemId("GI_EXAM");
        examItem.setExamItemName("无痛胃肠镜");
        examItem.setExamItemValue("结论见图片内容");

        FeeItemInfoRequest feeItemInfo = new FeeItemInfoRequest();
        feeItemInfo.setFeeItemCode("GI_FEE");
        feeItemInfo.setFeeItemName("无痛胃肠镜");
        feeItemInfo.setExamItemInfos(Collections.singletonList(examItem));

        DeptInfoRequest deptInfo = new DeptInfoRequest();
        deptInfo.setDeptCode("ENDOSCOPY");
        deptInfo.setDeptName("内窥镜室");
        deptInfo.setFeeItemInfos(Collections.singletonList(feeItemInfo));
        return deptInfo;
    }

    private List<OcrExtractionRule> painlessGastroscopyRules() {
        return Arrays.asList(
                endoscopyRule(),
                pathologyRule("胃窦", "慢性炎症±；+", "活检部位：胃窦2块；病理诊断：慢性非萎缩性胃窦炎"),
                pathologyRule("胃体", "", "活检部位：胃窦2块；病理诊断：慢性非萎缩性胃窦炎"),
                pathologyRule("胃角", "", "活检部位：胃窦2块；病理诊断：慢性非萎缩性胃窦炎")
        );
    }

    private OcrExtractionRule endoscopyRule() {
        OcrExtractionRule rule = new OcrExtractionRule();
        rule.setImageName("电子内镜检查报告单");
        rule.setExamItemName("无痛胃肠镜诊断");
        rule.setCategory("诊断/检查结果");
        rule.setSummaryText("电子胃十二指肠镜检查：非活动性胃炎；电子结肠镜检查：结肠、直肠未见异常");
        rule.setResultText("非活动性胃炎");
        rule.setExpectedResult("非活动性胃炎");
        return rule;
    }

    private OcrExtractionRule pathologyRule(String examItemName, String resultText, String summaryText) {
        OcrExtractionRule rule = new OcrExtractionRule();
        rule.setImageName("消化疾病研究所病理");
        rule.setExamItemName(examItemName);
        rule.setCategory("诊断/检查结果");
        rule.setSummaryText(summaryText);
        rule.setResultText(resultText);
        rule.setExpectedResult(resultText);
        return rule;
    }

    private String classpathImageDataUrl(String path) throws IOException {
        byte[] bytes = readAllBytes(new ClassPathResource(path).getInputStream());
        return "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(bytes);
    }

    private byte[] readAllBytes(InputStream inputStream) throws IOException {
        try (InputStream in = inputStream; ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int length;
            while ((length = in.read(buffer)) != -1) {
                outputStream.write(buffer, 0, length);
            }
            return outputStream.toByteArray();
        }
    }

    private String firstNotBlank(String first, String second) {
        return isNotBlank(first) ? first : second;
    }

    private boolean isNotBlank(String text) {
        return text != null && !text.trim().isEmpty();
    }
}
