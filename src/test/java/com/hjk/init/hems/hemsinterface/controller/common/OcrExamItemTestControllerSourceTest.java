package com.hjk.init.hems.hemsinterface.controller.common;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import static org.junit.Assert.assertTrue;

public class OcrExamItemTestControllerSourceTest {

    @Test
    public void commonTestControllerShouldExposeSingleExamItemOcrEndpoint() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/hjk/init/hems/hemsinterface/controller/common/TestController.java")),
                StandardCharsets.UTF_8);

        assertTrue(source.contains("@PostMapping(\"ocr/exam-item\")"));
        assertTrue(source.contains("OcrSingleExamItemTestRequest"));
        assertTrue(source.contains("OcrSingleExamItemTestResponse"));
        assertTrue(source.contains("ocrExamItemTestService.execute(request)"));
    }
}
