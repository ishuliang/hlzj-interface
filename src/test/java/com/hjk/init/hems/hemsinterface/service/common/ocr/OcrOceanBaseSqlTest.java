package com.hjk.init.hems.hemsinterface.service.common.ocr;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class OcrOceanBaseSqlTest {

    @Test
    public void traceTableDdlShouldUseOnlyMysqlCompatibleSyntax() throws Exception {
        String ddl = new String(Files.readAllBytes(Paths.get("docs/sql/OcrExamResultRecord.sql")),
                StandardCharsets.UTF_8);

        assertTrue(ddl.contains("CREATE TABLE IF NOT EXISTS OcrExamResultRecord"));
        assertTrue(ddl.contains("AUTO_INCREMENT"));
        assertTrue(ddl.contains("LONGTEXT"));
        assertFalse(ddl.contains("SQL Server"));
        assertFalse(ddl.contains("OBJECT_ID"));
        assertFalse(ddl.contains("NVARCHAR"));
        assertFalse(ddl.contains("IDENTITY"));
    }

    @Test
    public void traceSqlShouldInsertDisabledOcrSwitchOnce() throws Exception {
        String ddl = new String(Files.readAllBytes(Paths.get("docs/sql/OcrExamResultRecord.sql")),
                StandardCharsets.UTF_8);

        assertTrue(ddl.contains("INSERT INTO sysconfig"));
        assertTrue(ddl.contains("'ocrEnhanceEnabled'"));
        assertTrue(ddl.contains("'关'"));
        assertTrue(ddl.contains("WHERE NOT EXISTS"));
        assertTrue(ddl.contains("ConfigKey = 'ocrEnhanceEnabled'"));
    }
}
