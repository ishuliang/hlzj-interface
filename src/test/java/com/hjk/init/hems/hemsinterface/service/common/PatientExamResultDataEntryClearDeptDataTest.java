package com.hjk.init.hems.hemsinterface.service.common;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import static org.junit.Assert.assertTrue;

public class PatientExamResultDataEntryClearDeptDataTest {

    @Test
    public void clearPatientDeptDataShouldDeleteSignsBeforeExamItems() throws IOException {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/hjk/init/hems/hemsinterface/service/common/PatientExamResultDataEntry.java")),
                StandardCharsets.UTF_8);
        int methodStart = source.indexOf("private void clearPatientDeptData");
        int methodEnd = source.indexOf("private void resetPatientConclusionInfo", methodStart);
        String methodSource = source.substring(methodStart, methodEnd);

        int signDelete = methodSource.indexOf("vocaPatientExamItemSignMapper.deleteByExample(signExample)");
        int examItemDelete = methodSource.indexOf("vocaPatientExamItemMapper.deleteByExample(examExample)");

        assertTrue("clearPatientDeptData should delete VocaPatientExamItemSign", signDelete >= 0);
        assertTrue("VocaPatientExamItemSign should be deleted before VocaPatientExamItem",
                signDelete < examItemDelete);
        assertTrue("VocaPatientExamItemSign should be deleted by idPatient",
                methodSource.contains("signExample.createCriteria().andEqualTo(\"idPatient\", idPatient)"));
    }
}
