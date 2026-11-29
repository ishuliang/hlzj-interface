package com.hjk.init.hems.hemsinterface.service.common;

import com.hjk.init.hems.hemsinterface.domain.bo.ExamItemInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewExamData;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewExamItemSign;
import org.junit.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class PatientExamResultDataEntryExamItemSignTest {

    @Test
    public void pacsExamItemShouldKeepSummaryAndImageDescriptionSeparated() {
        ReportViewExamData data = new ReportViewExamData();
        data.setDeptType("PACS");
        data.setExamItemValue("检查项小结");
        data.setExamItemView("影像描述");

        ExamItemInfoRequest request = ReflectionTestUtils.invokeMethod(
                new PatientExamResultDataEntry(), "buildExamItemInfoRequest", data);

        assertEquals("检查项小结", request.getExamItemValue());
        assertEquals("影像描述", request.getExamItemView());
    }

    @Test
    public void pacsImageDescriptionShouldNotFillBlankExamItemSummary() {
        ReportViewExamData data = new ReportViewExamData();
        data.setDeptType("PACS");
        data.setExamItemValue(null);
        data.setExamItemView("影像描述");

        ExamItemInfoRequest request = ReflectionTestUtils.invokeMethod(
                new PatientExamResultDataEntry(), "buildExamItemInfoRequest", data);

        assertNull(request.getExamItemValue());
        assertEquals("影像描述", request.getExamItemView());
    }

    @Test
    public void nonBlankExamItemSignValueShouldBeTheOnlySignForTheSameExamItem() {
        List<ReportViewExamItemSign> merged = PatientExamResultDataEntry.mergeExamItemSigns(
                Collections.singletonList(examData(101, "1001", "最终影像描述")),
                Arrays.asList(
                        fallbackSign(101, "旧影像描述一"),
                        fallbackSign(101, "旧影像描述二")));

        assertEquals(Collections.singletonList("最终影像描述"), signValues(merged, 101));
    }

    @Test
    public void blankExamItemSignValueShouldFallBackToExistingSignDetails() {
        List<ReportViewExamItemSign> merged = PatientExamResultDataEntry.mergeExamItemSigns(
                Collections.singletonList(examData(101, "1001", " ")),
                Arrays.asList(
                        fallbackSign(101, "旧影像描述一"),
                        fallbackSign(101, "旧影像描述二")));

        assertEquals(Arrays.asList("旧影像描述一", "旧影像描述二"), signValues(merged, 101));
    }

    @Test
    public void mixedBatchShouldChooseSignValuePerPatientExamItem() {
        List<ReportViewExamItemSign> merged = PatientExamResultDataEntry.mergeExamItemSigns(
                Arrays.asList(
                        examData(101, "1001", "检查项一最终描述"),
                        examData(102, "1002", null)),
                Arrays.asList(
                        fallbackSign(101, "检查项一旧描述"),
                        fallbackSign(102, "检查项二旧描述")));

        assertEquals(Collections.singletonList("检查项一最终描述"), signValues(merged, 101));
        assertEquals(Collections.singletonList("检查项二旧描述"), signValues(merged, 102));
    }

    private ReportViewExamData examData(Integer idPatientExamItem, String idExamItem, String examItemView) {
        ReportViewExamData data = new ReportViewExamData();
        data.setPatientId("1");
        data.setIdPatientExamItem(idPatientExamItem);
        data.setExamItemCode(idExamItem);
        data.setExamItemView(examItemView);
        return data;
    }

    private ReportViewExamItemSign fallbackSign(Integer idPatientExamItem, String signValue) {
        ReportViewExamItemSign sign = new ReportViewExamItemSign();
        sign.setIdPatient("1");
        sign.setIdPatientExamItem(idPatientExamItem);
        sign.setSignValue(signValue);
        return sign;
    }

    private List<String> signValues(List<ReportViewExamItemSign> signs, Integer idPatientExamItem) {
        return signs.stream()
                .filter(sign -> idPatientExamItem.equals(sign.getIdPatientExamItem()))
                .map(ReportViewExamItemSign::getSignValue)
                .collect(Collectors.toList());
    }
}
