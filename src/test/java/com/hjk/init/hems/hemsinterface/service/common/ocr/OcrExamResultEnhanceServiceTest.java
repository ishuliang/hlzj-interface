package com.hjk.init.hems.hemsinterface.service.common.ocr;

import com.hjk.init.hems.hemsinterface.domain.bo.*;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.*;
import com.hjk.init.hems.hemsinterface.domain.tr.OcrExamResultRecord;
import com.hjk.init.hems.hemsinterface.service.SysConfigService;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@RunWith(MockitoJUnitRunner.class)
public class OcrExamResultEnhanceServiceTest {

    @Mock private SysConfigService sysConfigService;
    @Mock private OcrExtractionRuleService ruleService;
    @Mock private OcrPromptBuilder promptBuilder;
    @Mock private OcrImagePayloadService imagePayloadService;
    @Mock private MultimodalModelClient modelClient;
    @Mock private OcrResultMerger merger;
    @Mock private OcrExamResultRecordService recordService;
    @InjectMocks private OcrExamResultEnhanceService service;

    @Before
    public void setUp() {
        ReflectionTestUtils.setField(service, "ruleVersion", "renji-20260603");
        ReflectionTestUtils.setField(service, "modelName", "Qwen/Qwen3.5-27B-3");
        ReflectionTestUtils.setField(service, "imageMode", "url");
        ReflectionTestUtils.setField(service, "maxTokens", 1024);
        ReflectionTestUtils.setField(service, "maxImageBytes", 1024L);
        ReflectionTestUtils.setField(service, "maxImagesPerPatient", 20);
    }

    @Test
    public void switchOffShouldReturnOriginalDataWithoutCallingModel() {
        when(sysConfigService.getConfigValue("ocrEnhanceEnabled")).thenReturn("0");
        List<PatientInfoRequest> requests = Collections.singletonList(patient());

        List<PatientInfoRequest> result = service.enhance(requests);

        assertEquals(requests, result);
        verifyZeroInteractions(modelClient);
        verifyZeroInteractions(recordService);
    }

    @Test
    public void successfulOcrShouldMergeAndRecordApplied() {
        when(sysConfigService.getConfigValue("ocrEnhanceEnabled")).thenReturn("1");
        when(ruleService.findCandidates(anyString(), anyString(), anyString(), anyString(), anyString()))
                .thenReturn(Collections.singletonList(rule()));
        OcrImagePayload payload = new OcrImagePayload();
        payload.setImageUrl("http://example.com/a.jpg");
        when(imagePayloadService.fromUrl(anyString(), anyString(), anyLong())).thenReturn(payload);
        when(promptBuilder.build(any(OcrTaskContext.class))).thenReturn("只返回JSON");
        OcrModelResult modelResult = modelResult(0.9D);
        when(modelClient.extract(any(OcrModelRequest.class))).thenReturn(modelResult);
        when(merger.merge(any(DeptInfoRequest.class), any(FeeItemInfoRequest.class), any(OcrModelResult.class)))
                .thenReturn(true);

        service.enhance(Collections.singletonList(patient()));

        verify(merger).merge(any(DeptInfoRequest.class), any(FeeItemInfoRequest.class), eq(modelResult));
        ArgumentCaptor<OcrExamResultRecord> captor = ArgumentCaptor.forClass(OcrExamResultRecord.class);
        verify(recordService).save(captor.capture());
        assertEquals("APPLIED", captor.getValue().getApplyStatus());
        assertEquals(Integer.valueOf(1), captor.getValue().getMatched());
        assertEquals("Qwen/Qwen3.5-27B-3", captor.getValue().getModelName());
    }

    @Test
    public void recordContextShouldNotExposeRuleSampleValuesAsExtractedResults() {
        when(sysConfigService.getConfigValue("ocrEnhanceEnabled")).thenReturn("1");
        when(ruleService.findCandidates(anyString(), anyString(), anyString(), anyString(), anyString()))
                .thenReturn(Collections.singletonList(ruleWithSampleValues()));
        OcrImagePayload payload = new OcrImagePayload();
        payload.setImageUrl("http://example.com/a.jpg");
        when(imagePayloadService.fromUrl(anyString(), anyString(), anyLong())).thenReturn(payload);
        when(promptBuilder.build(any(OcrTaskContext.class))).thenReturn("只返回JSON");
        OcrModelResult modelResult = modelResult(0.9D);
        when(modelClient.extract(any(OcrModelRequest.class))).thenReturn(modelResult);
        when(merger.merge(any(DeptInfoRequest.class), any(FeeItemInfoRequest.class), any(OcrModelResult.class)))
                .thenReturn(true);

        service.enhance(Collections.singletonList(patient()));

        ArgumentCaptor<OcrExamResultRecord> captor = ArgumentCaptor.forClass(OcrExamResultRecord.class);
        verify(recordService).save(captor.capture());
        OcrExamResultRecord record = captor.getValue();
        assertFalse(record.getCandidateRulesJson().contains("expectedResult"));
        assertFalse(record.getCandidateRulesJson().contains("resultText"));
        assertFalse(record.getCandidateRulesJson().contains("summaryText"));
        assertFalse(record.getCandidateRulesJson().contains("-1.7"));
        assertFalse(record.getCandidateRulesJson().contains("骨量减少"));
        assertFalse(record.getRequestContextJson().contains("expectedResult"));
        assertFalse(record.getRequestContextJson().contains("resultText"));
        assertFalse(record.getRequestContextJson().contains("summaryText"));
        assertFalse(record.getRequestContextJson().contains("-1.7"));
        assertFalse(record.getRequestContextJson().contains("骨量减少"));
    }

    @Test
    public void recordShouldSnapshotAllExamItemsInFeeWhenModelMayUpdateMultipleItems() {
        when(sysConfigService.getConfigValue("ocrEnhanceEnabled")).thenReturn("1");
        ArgumentCaptor<String> imageContextCaptor = ArgumentCaptor.forClass(String.class);
        when(ruleService.findCandidates(anyString(), anyString(), anyString(), imageContextCaptor.capture(), anyString()))
                .thenReturn(Collections.singletonList(rule()));
        OcrImagePayload payload = new OcrImagePayload();
        payload.setImageUrl("http://example.com/path/bmd-report.jpg");
        when(imagePayloadService.fromUrl(anyString(), anyString(), anyLong())).thenReturn(payload);
        when(promptBuilder.build(any(OcrTaskContext.class))).thenReturn("只返回JSON");
        when(modelClient.extract(any(OcrModelRequest.class))).thenReturn(modelResult(0.9D));
        when(merger.merge(any(DeptInfoRequest.class), any(FeeItemInfoRequest.class), any(OcrModelResult.class)))
                .thenReturn(true);

        service.enhance(Collections.singletonList(patientWithTwoExamItems()));

        ArgumentCaptor<OcrExamResultRecord> captor = ArgumentCaptor.forClass(OcrExamResultRecord.class);
        verify(recordService).save(captor.capture());
        assertTrue(captor.getValue().getBeforeExamItemJson().contains("T值"));
        assertTrue(captor.getValue().getBeforeExamItemJson().contains("Z值"));
        assertTrue(captor.getValue().getAfterExamItemJson().contains("T值"));
        assertTrue(captor.getValue().getAfterExamItemJson().contains("Z值"));
        assertTrue(imageContextCaptor.getValue().contains("bmd-report.jpg"));
    }

    @Test
    public void hemodynamicsModelResultShouldMergeFormattedSummaryThroughEnhanceForTestRecords() {
        ReflectionTestUtils.setField(service, "merger", new OcrResultMerger());
        when(sysConfigService.getConfigValue("ocrEnhanceEnabled")).thenReturn("1");
        when(ruleService.findCandidates(anyString(), anyString(), anyString(), anyString(), anyString()))
                .thenReturn(Arrays.asList(hemodynamicsRule("右侧baPWV"), hemodynamicsRule("左侧baPWV"),
                        hemodynamicsRule("右侧ABI"), hemodynamicsRule("左侧ABI")));
        OcrImagePayload payload = new OcrImagePayload();
        payload.setImageUrl("http://example.com/hemodynamics.jpg");
        when(imagePayloadService.fromUrl(anyString(), anyString(), anyLong())).thenReturn(payload);
        when(promptBuilder.build(any(OcrTaskContext.class))).thenReturn("只返回JSON");
        when(modelClient.extract(any(OcrModelRequest.class))).thenReturn(hemodynamicsModelResult());

        PatientInfoRequest patient = hemodynamicsPatient();
        List<OcrExamResultRecord> records = service.enhanceForTestRecords(patient);
        ExamItemInfoRequest examItem = patient.getDeptInfos().get(0).getFeeItemInfos().get(0).getExamItemInfos().get(0);
        FeeItemInfoRequest feeItem = patient.getDeptInfos().get(0).getFeeItemInfos().get(0);

        assertEquals(1, records.size());
        assertEquals("APPLIED", records.get(0).getApplyStatus());
        assertEquals("baPWV:与健康的67岁男性相比稍硬；ABI:本次检查结果在正常范围内", feeItem.getSummary());
        assertTrue(examItem.getExamItemValue().contains("右侧baPWV：1913"));
        assertTrue(examItem.getExamItemValue().contains("左侧baPWV：1818"));
        assertTrue(examItem.getExamItemValue().contains("右侧ABI：1.13"));
        assertTrue(examItem.getExamItemValue().contains("左侧ABI：1.19"));
        assertTrue(examItem.getExamItemValue().contains("baPWV:与健康的67岁男性相比稍硬"));
        assertTrue(examItem.getExamItemValue().contains("ABI:本次检查结果在正常范围内"));
    }

    @Test
    public void noCandidateRuleShouldSkipWithoutRecordAndModelCall() {
        when(sysConfigService.getConfigValue("ocrEnhanceEnabled")).thenReturn("1");
        when(ruleService.findCandidates(anyString(), anyString(), anyString(), anyString(), anyString()))
                .thenReturn(Collections.emptyList());

        service.enhance(Collections.singletonList(patient()));

        verifyZeroInteractions(modelClient);
        verifyZeroInteractions(imagePayloadService);
        verifyZeroInteractions(recordService);
    }

    @Test
    public void lowConfidenceShouldRecordSkippedLowConfidenceWithoutMerge() {
        when(sysConfigService.getConfigValue("ocrEnhanceEnabled")).thenReturn("1");
        when(ruleService.findCandidates(anyString(), anyString(), anyString(), anyString(), anyString()))
                .thenReturn(Collections.singletonList(rule()));
        OcrImagePayload payload = new OcrImagePayload();
        payload.setImageUrl("http://example.com/a.jpg");
        when(imagePayloadService.fromUrl(anyString(), anyString(), anyLong())).thenReturn(payload);
        when(promptBuilder.build(any(OcrTaskContext.class))).thenReturn("只返回JSON");
        when(modelClient.extract(any(OcrModelRequest.class))).thenReturn(modelResult(0.5D));

        service.enhance(Collections.singletonList(patient()));

        verifyZeroInteractions(merger);
        ArgumentCaptor<OcrExamResultRecord> captor = ArgumentCaptor.forClass(OcrExamResultRecord.class);
        verify(recordService).save(captor.capture());
        assertEquals("SKIPPED_LOW_CONFIDENCE", captor.getValue().getApplyStatus());
    }

    @Test
    public void unmatchedImageShouldRecordNoChangeWithoutMerge() {
        when(sysConfigService.getConfigValue("ocrEnhanceEnabled")).thenReturn("1");
        when(ruleService.findCandidates(anyString(), anyString(), anyString(), anyString(), anyString()))
                .thenReturn(Collections.singletonList(rule()));
        OcrImagePayload payload = new OcrImagePayload();
        payload.setImageUrl("http://example.com/not-target.jpg");
        when(imagePayloadService.fromUrl(anyString(), anyString(), anyLong())).thenReturn(payload);
        when(promptBuilder.build(any(OcrTaskContext.class))).thenReturn("只返回JSON");
        OcrModelResult unmatched = new OcrModelResult();
        unmatched.setMatched(false);
        unmatched.setConfidence(0.95D);
        when(modelClient.extract(any(OcrModelRequest.class))).thenReturn(unmatched);

        service.enhance(Collections.singletonList(patient()));

        verifyZeroInteractions(merger);
        ArgumentCaptor<OcrExamResultRecord> captor = ArgumentCaptor.forClass(OcrExamResultRecord.class);
        verify(recordService).save(captor.capture());
        assertEquals("NO_CHANGE", captor.getValue().getApplyStatus());
        assertEquals(Integer.valueOf(0), captor.getValue().getMatched());
    }

    @Test
    public void shouldRespectMaxImagesPerPatient() {
        ReflectionTestUtils.setField(service, "maxImagesPerPatient", 1);
        when(sysConfigService.getConfigValue("ocrEnhanceEnabled")).thenReturn("1");
        when(ruleService.findCandidates(anyString(), anyString(), anyString(), anyString(), anyString()))
                .thenReturn(Collections.singletonList(rule()));
        OcrImagePayload payload = new OcrImagePayload();
        payload.setImageUrl("http://example.com/a.jpg");
        when(imagePayloadService.fromUrl(anyString(), anyString(), anyLong())).thenReturn(payload);
        when(promptBuilder.build(any(OcrTaskContext.class))).thenReturn("只返回JSON");
        when(modelClient.extract(any(OcrModelRequest.class))).thenReturn(modelResult(0.9D));
        when(merger.merge(any(DeptInfoRequest.class), any(FeeItemInfoRequest.class), any(OcrModelResult.class)))
                .thenReturn(true);

        service.enhance(Collections.singletonList(patientWithTwoImages()));

        verify(modelClient, times(1)).extract(any(OcrModelRequest.class));
        verify(recordService, times(1)).save(any(OcrExamResultRecord.class));
    }

    @Test
    public void emptyOrNonRuleImagesShouldNotConsumeMaxImageLimitBeforeEligibleImage() {
        ReflectionTestUtils.setField(service, "maxImagesPerPatient", 1);
        when(sysConfigService.getConfigValue("ocrEnhanceEnabled")).thenReturn("1");
        when(ruleService.findCandidates(anyString(), anyString(), anyString(), anyString(), anyString()))
                .thenReturn(Collections.singletonList(rule()));
        OcrImagePayload payload = new OcrImagePayload();
        payload.setImageUrl("http://example.com/ok.jpg");
        when(imagePayloadService.fromUrl(anyString(), anyString(), anyLong())).thenReturn(payload);
        when(promptBuilder.build(any(OcrTaskContext.class))).thenReturn("只返回JSON");
        when(modelClient.extract(any(OcrModelRequest.class))).thenReturn(modelResult(0.9D));
        when(merger.merge(any(DeptInfoRequest.class), any(FeeItemInfoRequest.class), any(OcrModelResult.class)))
                .thenReturn(true);

        service.enhance(Collections.singletonList(patientWithBadAndGoodImages()));

        verify(modelClient, times(1)).extract(any(OcrModelRequest.class));
        ArgumentCaptor<OcrExamResultRecord> captor = ArgumentCaptor.forClass(OcrExamResultRecord.class);
        verify(recordService, times(1)).save(captor.capture());
        assertEquals("http://example.com/ok.jpg", captor.getValue().getImageUrl());
        assertEquals("APPLIED", captor.getValue().getApplyStatus());
    }

    @Test
    public void emptyAndNoRuleImagesShouldSkipWithoutRecordAndModelCall() {
        when(sysConfigService.getConfigValue("ocrEnhanceEnabled")).thenReturn("1");
        when(ruleService.findCandidates(anyString(), anyString(), anyString(), anyString(), anyString()))
                .thenReturn(Collections.emptyList());

        service.enhance(Collections.singletonList(patientWithBadAndGoodImages()));

        verifyZeroInteractions(modelClient);
        verifyZeroInteractions(imagePayloadService);
        verifyZeroInteractions(recordService);
    }

    private PatientInfoRequest patient() {
        ExamItemCheckUrl image = image("http://example.com/a.jpg");
        ExamItemInfoRequest exam = exam(image);
        FeeItemInfoRequest fee = fee(exam);
        DeptInfoRequest dept = dept(fee);
        PatientInfoRequest patient = new PatientInfoRequest();
        patient.setPatientCode("26041600084");
        patient.setDeptInfos(Collections.singletonList(dept));
        return patient;
    }

    private PatientInfoRequest hemodynamicsPatient() {
        ExamItemCheckUrl image = image("http://example.com/hemodynamics.jpg");
        image.setExamCheckFileName("动脉血管健康状况评估.jpg");

        ExamItemInfoRequest exam = new ExamItemInfoRequest();
        exam.setExamItemId("HEMO_EXAM");
        exam.setExamItemName("血液动力学监测(新)早期动脉硬化检测");
        exam.setExamItemCheckUrls(Collections.singletonList(image));

        FeeItemInfoRequest fee = new FeeItemInfoRequest();
        fee.setFeeItemCode("HEMO_FEE");
        fee.setFeeItemName("血液动力学监测(新)");
        fee.setExamItemInfos(Collections.singletonList(exam));

        DeptInfoRequest dept = new DeptInfoRequest();
        dept.setDeptCode("HEALTH");
        dept.setDeptName("健康管理中心");
        dept.setFeeItemInfos(Collections.singletonList(fee));

        PatientInfoRequest patient = new PatientInfoRequest();
        patient.setPatientCode("26041600084");
        patient.setDeptInfos(Collections.singletonList(dept));
        return patient;
    }

    private PatientInfoRequest patientWithTwoImages() {
        ExamItemInfoRequest exam = exam(image("http://example.com/a.jpg"), image("http://example.com/b.jpg"));
        PatientInfoRequest patient = new PatientInfoRequest();
        patient.setPatientCode("26041600084");
        patient.setDeptInfos(Collections.singletonList(dept(fee(exam))));
        return patient;
    }

    private PatientInfoRequest patientWithBadAndGoodImages() {
        ExamItemInfoRequest exam = exam(null, image("http://example.com/ok.jpg"));
        PatientInfoRequest patient = new PatientInfoRequest();
        patient.setPatientCode("26041600084");
        patient.setDeptInfos(Collections.singletonList(dept(fee(exam))));
        return patient;
    }

    private PatientInfoRequest patientWithTwoExamItems() {
        ExamItemInfoRequest first = exam(image("http://example.com/path/bmd-report.jpg"));
        ExamItemInfoRequest second = new ExamItemInfoRequest();
        second.setExamItemId("2");
        second.setExamItemName("Z值");
        PatientInfoRequest patient = new PatientInfoRequest();
        patient.setPatientCode("26041600084");
        FeeItemInfoRequest fee = fee(first);
        fee.setExamItemInfos(Arrays.asList(first, second));
        patient.setDeptInfos(Collections.singletonList(dept(fee)));
        return patient;
    }

    private DeptInfoRequest dept(FeeItemInfoRequest fee) {
        DeptInfoRequest dept = new DeptInfoRequest();
        dept.setDeptCode("D1");
        dept.setDeptName("骨密度检测");
        dept.setSummary("未见明显异常");
        dept.setFeeItemInfos(Collections.singletonList(fee));
        return dept;
    }

    private FeeItemInfoRequest fee(ExamItemInfoRequest exam) {
        FeeItemInfoRequest fee = new FeeItemInfoRequest();
        fee.setFeeItemCode("F1");
        fee.setFeeItemName("骨密度检测");
        fee.setExamItemInfos(Collections.singletonList(exam));
        return fee;
    }

    private ExamItemInfoRequest exam(ExamItemCheckUrl... images) {
        ExamItemInfoRequest exam = new ExamItemInfoRequest();
        exam.setExamItemId("1");
        exam.setExamItemName("T值");
        exam.setExamItemCheckUrls(Arrays.asList(images));
        return exam;
    }

    private ExamItemCheckUrl image(String url) {
        ExamItemCheckUrl image = new ExamItemCheckUrl();
        image.setExamCheckFileUrl(url);
        image.setExamCheckFileType("1");
        return image;
    }

    private OcrExtractionRule rule() {
        OcrExtractionRule rule = new OcrExtractionRule();
        rule.setImageName("骨密度检测");
        rule.setExamItemName("T值");
        rule.setCategory("检查结论/检查结果");
        return rule;
    }

    private OcrExtractionRule ruleWithSampleValues() {
        OcrExtractionRule rule = rule();
        rule.setSummaryText("骨量减少，请注意预防。");
        rule.setResultText("-1.7");
        rule.setExpectedResult("-1.7");
        return rule;
    }

    private OcrExtractionRule hemodynamicsRule(String examItemName) {
        OcrExtractionRule rule = new OcrExtractionRule();
        rule.setImageName("动脉血管健康状况评估");
        rule.setExamItemName(examItemName);
        rule.setCategory("检查结果");
        return rule;
    }

    private OcrModelResult hemodynamicsModelResult() {
        OcrModelResult result = new OcrModelResult();
        result.setMatched(true);
        result.setConfidence(0.92D);
        result.setMatchedRules(Arrays.asList(hemodynamicsRule("右侧baPWV"), hemodynamicsRule("左侧baPWV"),
                hemodynamicsRule("右侧ABI"), hemodynamicsRule("左侧ABI")));
        result.setExamItems(Arrays.asList(
                modelItem("右侧baPWV", "1913", "cm/s"),
                modelItem("左侧baPWV", "1818", "cm/s"),
                modelItem("右侧ABI", "1.13", null),
                modelItem("左侧ABI", "1.19", null)
        ));
        OcrSummaryMerge summary = new OcrSummaryMerge();
        summary.setAction("APPEND");
        summary.setAppendText("与健康的67岁男性相比稍硬；本次检查结果在正常范围内");
        result.setSummaryMerge(summary);
        return result;
    }

    private OcrExamItemResult modelItem(String name, String value, String unit) {
        OcrExamItemResult item = new OcrExamItemResult();
        item.setExamItemName(name);
        item.setResultValue(value);
        item.setUnit(unit);
        item.setConfidence(0.9D);
        return item;
    }

    private OcrModelResult modelResult(Double confidence) {
        OcrModelResult result = new OcrModelResult();
        result.setMatched(true);
        result.setConfidence(confidence);
        result.setMatchedRules(Collections.singletonList(rule()));
        return result;
    }
}
