package com.hjk.init.hems.hemsinterface.service.common.ocr;

import com.hjk.init.hems.hemsinterface.domain.bo.DeptInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ExamItemInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.FeeItemInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrExtractionRule;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrModelRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrModelResult;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrTaskContext;
import com.hjk.init.hems.hemsinterface.service.common.ocr.impl.MultimodalModelClientImpl;
import org.junit.Assume;
import org.junit.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 真实模型集成测试，默认跳过。
 *
 * <p>运行示例：</p>
 * <pre>
 * mvn test -Dtest=OcrHemodynamicsLiveModelIntegrationTest \
 *   -Dhems.ocr.live-model-test=true \
 *   -Dhems.ocr.live-image-file=D:/tmp/hemodynamics.jpg \
 *   -Dhems.ocr.api-key-file=D:/tmp/ocr_model_api_key.txt
 * </pre>
 *
 * <p>也可以使用图片 URL。请通过环境变量、临时密钥文件或命令行参数传入 API Key，不要写入代码：</p>
 * <pre>
 * mvn test -Dtest=OcrHemodynamicsLiveModelIntegrationTest \
 *   -Dhems.ocr.live-model-test=true \
 *   -Dhems.ocr.live-image-url=http://example.com/hemodynamics.jpg \
 *   -Dhems.ocr.api-key-file=D:/tmp/ocr_model_api_key.txt
 * </pre>
 */
public class OcrHemodynamicsLiveModelIntegrationTest {

    @Test
    public void liveModelShouldExtractHemodynamicsImageAndMergeOrderedSummary() throws Exception {
        Assume.assumeTrue("set -Dhems.ocr.live-model-test=true to run live OCR model integration test",
                Boolean.parseBoolean(System.getProperty("hems.ocr.live-model-test", "false")));

        String modelUrl = System.getProperty("hems.ocr.model-url", "https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions");
        String apiKey = resolveApiKey();
        String imageUrl = resolveImageUrl();
        Assume.assumeTrue("OCR model url is required", isNotBlank(modelUrl));
        Assume.assumeTrue("OCR model api key is required, set -Dhems.ocr.api-key-file, -DOCR_MODEL_API_KEY or env OCR_MODEL_API_KEY", isNotBlank(apiKey));
        Assume.assumeTrue("image is required, save it to src/test/resources/ocr/hemodynamics.jpg or set -Dhems.ocr.live-image-url / -Dhems.ocr.live-image-file", isNotBlank(imageUrl));

        DeptInfoRequest deptInfo = hemodynamicsDept();
        FeeItemInfoRequest feeItemInfo = deptInfo.getFeeItemInfos().get(0);
        OcrModelResult modelResult = callLiveModel(modelUrl, apiKey, imageUrl, deptInfo, feeItemInfo);

        assertThat(modelResult.getMatched()).isTrue();
        assertThat(modelResult.getConfidence()).isGreaterThanOrEqualTo(0.75D);

        boolean changed = new OcrResultMerger().merge(deptInfo, feeItemInfo, modelResult);

        assertThat(changed).isTrue();
        assertThat(feeItemInfo.getSummary())
                .isEqualTo("baPWV:与健康的49岁男性相比标准范围内；ABI:本次检查结果在正常范围内");
        assertThat(feeItemInfo.getExamItemInfos().get(0).getExamItemValue())
                .contains("右侧baPWV：1245")
                .contains("左侧baPWV：1189")
                .contains("右侧ABI：1.00")
                .contains("左侧ABI：1.12")
                .contains("baPWV:与健康的49岁男性相比标准范围内")
                .contains("ABI:本次检查结果在正常范围内");
    }

    private OcrModelResult callLiveModel(String modelUrl, String apiKey, String imageUrl,
                                         DeptInfoRequest deptInfo, FeeItemInfoRequest feeItemInfo) {
        MultimodalModelClientImpl client = new MultimodalModelClientImpl();
        ReflectionTestUtils.setField(client, "modelUrl", modelUrl);
        ReflectionTestUtils.setField(client, "apiKey", apiKey);
        ReflectionTestUtils.setField(client, "timeoutMs", Integer.parseInt(System.getProperty("hems.ocr.timeout-ms", "60000")));

        OcrTaskContext context = new OcrTaskContext();
        context.setPatientCode("LIVE_HEMODYNAMICS_TEST");
        context.setDeptInfo(deptInfo);
        context.setFeeItemInfo(feeItemInfo);
        context.setCandidateRules(Arrays.asList(
                hemodynamicsRule("右侧baPWV"),
                hemodynamicsRule("左侧baPWV"),
                hemodynamicsRule("右侧ABI"),
                hemodynamicsRule("左侧ABI")
        ));

        OcrModelRequest request = new OcrModelRequest();
        request.setPrompt(new OcrPromptBuilder().build(context));
        request.setImageUrl(imageUrl);
        request.setModelName(System.getProperty("hems.ocr.model-name", "qwen3.5-27b"));
        request.setMaxTokens(Integer.parseInt(System.getProperty("hems.ocr.max-tokens", "2048")));
        return client.extract(request);
    }

    private DeptInfoRequest hemodynamicsDept() {
        ExamItemInfoRequest examItem = new ExamItemInfoRequest();
        examItem.setExamItemId("HEMODYNAMICS_EXAM");
        examItem.setExamItemName("血液动力学监测(新)早期动脉硬化检测");

        FeeItemInfoRequest feeItemInfo = new FeeItemInfoRequest();
        feeItemInfo.setFeeItemCode("HEMODYNAMICS_FEE");
        feeItemInfo.setFeeItemName("血液动力学监测(新)");
        feeItemInfo.setExamItemInfos(Collections.singletonList(examItem));

        DeptInfoRequest deptInfo = new DeptInfoRequest();
        deptInfo.setDeptCode("HEALTH_MANAGEMENT_CENTER");
        deptInfo.setDeptName("健康管理中心");
        deptInfo.setFeeItemInfos(Collections.singletonList(feeItemInfo));
        return deptInfo;
    }

    private OcrExtractionRule hemodynamicsRule(String examItemName) {
        OcrExtractionRule rule = new OcrExtractionRule();
        rule.setImageName("动脉血管健康状况评估");
        rule.setExamItemName(examItemName);
        rule.setCategory("检查结果");
        rule.setSummaryText("与健康的49岁男性相比标准范围内；本次检查结果在正常范围内");
        rule.setResultText(sampleResult(examItemName));
        rule.setExpectedResult(sampleResult(examItemName));
        return rule;
    }

    private String sampleResult(String examItemName) {
        if ("右侧baPWV".equals(examItemName)) {
            return "1245";
        }
        if ("左侧baPWV".equals(examItemName)) {
            return "1189";
        }
        if ("右侧ABI".equals(examItemName)) {
            return "1.00";
        }
        if ("左侧ABI".equals(examItemName)) {
            return "1.12";
        }
        return "";
    }

    private String resolveImageUrl() throws IOException {
        String configuredUrl = System.getProperty("hems.ocr.live-image-url");
        if (isNotBlank(configuredUrl)) {
            return configuredUrl;
        }
        String imageFile = System.getProperty("hems.ocr.live-image-file", "src/test/resources/ocr/hemodynamics.jpg");
        File file = new File(imageFile);
        if (!file.exists() || !file.isFile()) {
            return null;
        }
        byte[] bytes = readAllBytes(file);
        return "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(bytes);
    }

    private byte[] readAllBytes(File file) throws IOException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        try (FileInputStream inputStream = new FileInputStream(file)) {
            byte[] buffer = new byte[8192];
            int length;
            while ((length = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, length);
            }
        }
        return outputStream.toByteArray();
    }

    private String resolveApiKey() throws IOException {
        String apiKeyFile = System.getProperty("hems.ocr.api-key-file");
        if (isNotBlank(apiKeyFile)) {
            return new String(readAllBytes(new File(apiKeyFile)), java.nio.charset.StandardCharsets.UTF_8).trim();
        }
        return firstNotBlank(System.getProperty("OCR_MODEL_API_KEY"), System.getenv("OCR_MODEL_API_KEY"));
    }

    private String firstNotBlank(String first, String second) {
        return isNotBlank(first) ? first : second;
    }

    private boolean isNotBlank(String text) {
        return text != null && !text.trim().isEmpty();
    }
}
