package com.hjk.init.hems.hemsinterface.mapper.wj.common;

import org.junit.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.util.StreamUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SyncExamDataMapperXmlTest {

    @Test
    public void reportQueriesMustReturnPatientDisplayFieldsAndSourceExtendPresence() throws IOException {
        for (String resource : mapperResources()) {
            String select = selectBlock(readMapper(resource), "queryExamResultDataByPatientCodes")
                    .replaceAll("\\s+", " ").toLowerCase();
            assertTrue(resource, select.contains("vpe.physicaltypename as physicaltypename"));
            assertTrue(resource, select.contains("vp.taskname as taskname"));
            assertTrue(resource, select.contains("vp.registername as registername"));
            assertTrue(resource, select.contains(" as registeruserid"));
            assertTrue(resource, select.contains("is null then 0 else 1 end as physicalinfopresent"));
            assertFalse(resource + " must not establish a task relation", select.contains(" as idtask"));
        }
    }

    @Test
    public void shouldSelectPositionTypeInAllUserDictQueries() throws IOException {
        for (String resource : mapperResources()) {
            String xml = readMapper(resource);
            assertTrue(resource + " should expose positionType", xml.toLowerCase().contains("positiontype as positiontype"));
        }
    }

    @Test
    public void shouldQueryPatientPicsSeparatelyFromExamItemDetails() throws IOException {
        for (String resource : mapperResources()) {
            String xml = readMapper(resource);
            String examResultSelect = selectBlock(xml, "queryExamResultDataByPatientCodes");

            assertTrue(resource + " should define the patient picture batch query",
                    xml.contains("<select id=\"queryPatientPicsByPatientCodes\""));
            assertFalse(resource + " should not repeat patient pictures in exam item rows",
                    examResultSelect.toLowerCase().contains("vp.pic as pic"));
        }
    }

    @Test
    public void shouldAggregateConclusionSevereLevelWithSqlServerSyntax() throws IOException {
        String xml = readMapper("mapper/wj/common/SyncExamDataMapper.xml");
        String select = selectBlock(xml, "queryConclusionSevereLevelList");

        assertTrue(select.contains("MAX(ID_SevereLevel)"));
        assertTrue(select.contains("ISNULL(IS_State, 1)"));
        assertTrue(select.contains("group by LTRIM(RTRIM(ConclusionName))"));
    }

    @Test
    public void shouldSelectFinalExamItemSignValueAndPatientExamItemId() throws IOException {
        String xml = readMapper("mapper/wj/common/SyncExamDataMapper.xml");

        String examResultSelect = selectBlock(xml, "queryExamResultDataByPatientCodes");
        assertTrue(examResultSelect.contains("vpei.ExamItemSignValue as examItemView"));

        String signSelect = selectBlock(xml, "queryPatientExamItemSigns");
        assertTrue(signSelect.contains("vpei.ID_PatientExamItem as idPatientExamItem"));
    }

    @Test
    public void shouldPreferPatientExamItemNameAndFallbackToDictionary() throws IOException {
        for (String resource : mapperResources()) {
            String xml = readMapper(resource);
            String examResultSelect = selectBlock(xml, "queryExamResultDataByPatientCodes")
                    .replaceAll("\\s+", " ")
                    .toLowerCase();

            assertTrue(resource + " should preserve the patient result name and only use the dictionary as fallback",
                    examResultSelect.contains(
                            "coalesce(nullif(ltrim(rtrim(vpei.examitemname)), ''), "
                                    + "nullif(ltrim(rtrim(dei.examitemname)), '')) as examitemname"));
        }
    }

    private List<String> mapperResources() {
        return Arrays.asList(
                "mapper/wj/common/SyncExamDataMapper.xml",
                "mapper/wj/sqlserver/SyncExamDataMapper.xml",
                "mapper/wj/oceanbase/SyncExamDataMapper.xml"
        );
    }

    private String readMapper(String resource) throws IOException {
        return StreamUtils.copyToString(
                new ClassPathResource(resource).getInputStream(),
                StandardCharsets.UTF_8
        );
    }

    private String selectBlock(String xml, String selectId) {
        int start = xml.indexOf("<select id=\"" + selectId + "\"");
        int end = xml.indexOf("</select>", start);
        return xml.substring(start, end);
    }
}
