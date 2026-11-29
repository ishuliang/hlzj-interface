package com.hjk.init.hems.hemsinterface.service.weining;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import static org.junit.Assert.assertTrue;

public class WeiningExamDataServiceOcrSourceTest {

    @Test
    public void syncPatientByCodesShouldEnhanceOcrBeforeImportingPatientResult() throws Exception {
        String source = read("src/main/java/com/hjk/init/hems/hemsinterface/service/weining/impl/ExamDataServiceImpl.java");
        String methodBody = source.substring(source.indexOf("public void syncPatientByCodes"),
                source.indexOf("@Override", source.indexOf("public void syncPatientData")));

        int queryIndex = methodBody.indexOf("getPatientInfoRequestList(queryPatientCodeRequest)");
        int enhanceIndex = methodBody.indexOf("enhancePatientRequestsForOcr(");
        int importIndex = methodBody.indexOf("importPatientExamData(patientInfoRequest)");

        assertTrue("weining syncPatientByCodes should query patient rows", queryIndex > 0);
        assertTrue("weining syncPatientByCodes should enhance OCR rows before import", enhanceIndex > queryIndex);
        assertTrue("weining syncPatientByCodes should import after OCR enhancement", importIndex > enhanceIndex);
        assertTrue("weining service should inject OCR enhance service",
                source.contains("private OcrExamResultEnhanceService ocrExamResultEnhanceService;"));
        assertTrue("weining OCR enhancement should not fail the whole sync",
                source.contains("OCR增强失败，继续使用卫宁原始体检结果数据"));
        assertTrue("weining setFeeItems should prefer fee item summary",
                source.contains("? feeItemInfo.getSummary()"));
        assertTrue("weining setFeeItems should fallback to department summary when fee summary blank",
                source.contains(": examinationFormDepartImportBO.getDepartmentSummary()"));
    }

    private String read(String path) throws Exception {
        return new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
    }
}
