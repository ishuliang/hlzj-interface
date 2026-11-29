package com.hjk.init.hems.hemsinterface.service.common.ocr;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import static org.junit.Assert.assertTrue;

public class OcrConfigurationFileTest {

    @Test
    public void devAndProdShouldDeclareOcrModelProperties() throws IOException {
        assertOcrConfig("src/main/resources/application-dev.yml");
        assertOcrConfig("src/main/resources/application-prod.yml");
    }

    @Test
    public void shouldProvideOcrTraceTableDdl() throws IOException {
        String ddl = new String(Files.readAllBytes(Paths.get("docs/sql/OcrExamResultRecord.sql")),
                StandardCharsets.UTF_8);
        assertTrue(ddl.contains("CREATE TABLE"));
        assertTrue(ddl.contains("OcrExamResultRecord"));
        assertTrue(ddl.contains("PatientCode"));
        assertTrue(ddl.contains("ApplyStatus"));
        assertTrue(ddl.contains("ParsedResultJson"));
    }

    private void assertOcrConfig(String path) throws IOException {
        String yaml = new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
        assertTrue(path + " should declare hems root", yaml.contains("hems:"));
        assertTrue(path + " should declare ocr root", yaml.contains("  ocr:"));
        assertTrue(path + " should declare model url", yaml.contains("    model-url:"));
        assertTrue(path + " should declare model name", yaml.contains("    model-name:"));
        assertTrue(path + " should declare api key placeholder", yaml.contains("    api-key: ${OCR_MODEL_API_KEY:}"));
        assertTrue(path + " should declare rule version", yaml.contains("    rule-version: renji-20260603"));
        assertTrue(path + " should declare url image mode", yaml.contains("    image-mode: url"));
    }
}
