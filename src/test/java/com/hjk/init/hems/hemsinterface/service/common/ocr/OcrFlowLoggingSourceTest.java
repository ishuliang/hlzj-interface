package com.hjk.init.hems.hemsinterface.service.common.ocr;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import static org.junit.Assert.assertTrue;

public class OcrFlowLoggingSourceTest {

    @Test
    public void enhanceServiceShouldKeepFlowDiagnosisLogs() throws Exception {
        String source = read("src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrExamResultEnhanceService.java");

        assertTrue(source.contains("OCR增强入口"));
        assertTrue(source.contains("OCR增强患者开始"));
        assertTrue(source.contains("OCR增强单图开始"));
        assertTrue(source.contains("candidateRuleCount"));
        assertTrue(source.contains("promptHash"));
        assertTrue(source.contains("matchedRuleCount"));
        assertTrue(source.contains("OCR增强单图完成"));
        assertTrue(source.contains("OCR增强患者完成"));
    }

    @Test
    public void examItemTestServiceShouldKeepTestEndpointDiagnosisLogs() throws Exception {
        String source = read("src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrExamItemTestService.java");

        assertTrue(source.contains("@Slf4j"));
        assertTrue(source.contains("OCR单项测试入口"));
        assertTrue(source.contains("OCR单项测试BO构造完成"));
        assertTrue(source.contains("OCR单项测试图片构造"));
        assertTrue(source.contains("traceStatus"));
        assertTrue(source.contains("OCR单项测试完成"));
    }

    @Test
    public void downstreamServicesShouldKeepImageModelAndMergeDiagnosisLogs() throws Exception {
        String imageSource = read("src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrImagePayloadService.java");
        String modelSource = read("src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/impl/MultimodalModelClientImpl.java");
        String mergerSource = read("src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrResultMerger.java");

        assertTrue(imageSource.contains("OCR图片载荷开始"));
        assertTrue(imageSource.contains("OCR图片载荷完成"));
        assertTrue(modelSource.contains("OCR模型请求开始"));
        assertTrue(modelSource.contains("OCR模型请求完成"));
        assertTrue(modelSource.contains("responseLength"));
        assertTrue(mergerSource.contains("@Slf4j"));
        assertTrue(mergerSource.contains("OCR结果合并开始"));
        assertTrue(mergerSource.contains("OCR结果合并检查项写入"));
        assertTrue(mergerSource.contains("OCR结果合并完成"));
    }

    private String read(String path) throws Exception {
        return new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
    }
}
