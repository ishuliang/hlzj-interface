package com.hjk.init.hems.hemsinterface.service.common;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import static org.junit.Assert.assertTrue;

public class PatientExamResultDataEntryOcrSourceTest {

    @Test
    public void executeShouldEnhanceOcrBeforeImportingPatientResult() throws IOException {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/hjk/init/hems/hemsinterface/service/common/PatientExamResultDataEntry.java")),
                StandardCharsets.UTF_8);
        String executeBody = source.substring(source.indexOf("public void execute(Integer state)"),
                source.indexOf("public static void main"));

        int buildIndex = executeBody.indexOf("handleResultExamDataByFeeItem(examDataList, conclusionDataList)");
        int enhanceIndex = executeBody.indexOf("enhancePatientRequests(patientInfoRequests)");
        int importIndex = executeBody.indexOf("importPatientResult(patientInfoRequest)");

        assertTrue("execute(Integer) should build patient requests", buildIndex > 0);
        assertTrue("execute(Integer) should enhance OCR result before import", enhanceIndex > buildIndex);
        assertTrue("execute(Integer) should import after OCR enhancement", importIndex > enhanceIndex);
        assertTrue("entry should inject OCR enhance service",
                source.contains("private OcrExamResultEnhanceService ocrExamResultEnhanceService;"));
        assertTrue("entry should pass image file name into OCR matching context",
                source.contains("url.setExamCheckFileName(extractExamCheckFileName(picture.getExamCheckFile()))"));
    }
}
