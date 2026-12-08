package com.hjk.init.hems.hemsinterface.service.common.ocr;

import com.hjk.init.hems.hemsinterface.domain.bo.PatientInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrModelResult;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrSingleExamItemTestRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrSingleExamItemTestResponse;
import com.hjk.init.hems.hemsinterface.domain.tr.OcrExamResultRecord;
import com.alibaba.fastjson.JSON;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class OcrExamItemTestServiceTest {

    @Mock
    private OcrExamResultEnhanceService ocrExamResultEnhanceService;

    @InjectMocks
    private OcrExamItemTestService service;

    @Test
    public void shouldBuildSingleExamItemAndReturnEnhancedResult() {
        OcrModelResult modelResult = new OcrModelResult();
        modelResult.setMatched(true);
        modelResult.setConfidence(0.91D);
        OcrExamResultRecord firstRecord = new OcrExamResultRecord();
        firstRecord.setApplyStatus("APPLIED");
        firstRecord.setParsedResultJson(JSON.toJSONString(modelResult));
        OcrExamResultRecord secondRecord = new OcrExamResultRecord();
        secondRecord.setApplyStatus("NO_CHANGE");
        secondRecord.setParsedResultJson(JSON.toJSONString(modelResult));
        when(ocrExamResultEnhanceService.enhanceForTestRecords(any(PatientInfoRequest.class)))
                .thenReturn(Arrays.asList(firstRecord, secondRecord));

        OcrSingleExamItemTestRequest request = new OcrSingleExamItemTestRequest();
        request.setIdPatient(924);
        request.setIdPatientExamItem(200576);
        request.setExamItemValue("initial image conclusion");
        request.setDeptName("骨密度科");
        request.setDeptSummary("未见明显异常");
        request.setFeeItemName("骨密度检测");
        request.setExamItemName("T值");
        request.setImageUrls(Arrays.asList("http://example.com/a.jpg", "http://example.com/b.jpg?token=1"));

        OcrSingleExamItemTestResponse response = service.execute(request);

        ArgumentCaptor<PatientInfoRequest> captor = ArgumentCaptor.forClass(PatientInfoRequest.class);
        verify(ocrExamResultEnhanceService).enhanceForTestRecords(captor.capture());
        assertEquals(Integer.valueOf(924), response.getIdPatient());
        assertEquals("924", response.getPatientCode());
        assertEquals(Integer.valueOf(200576), response.getIdPatientExamItem());
        assertEquals("924", captor.getValue().getPatientCode());
        assertEquals("924", captor.getValue().getPatientId());
        assertEquals(Integer.valueOf(200576), captor.getValue().getDeptInfos().get(0).getFeeItemInfos().get(0)
                .getExamItemInfos().get(0).getIdPatientExamItem());
        assertEquals("initial image conclusion", captor.getValue().getDeptInfos().get(0).getFeeItemInfos().get(0)
                .getExamItemInfos().get(0).getExamItemValue());
        assertEquals("骨密度科", response.getDeptName());
        assertEquals("未见明显异常", response.getDeptSummary());
        assertEquals("骨密度检测", response.getFeeItemName());
        assertEquals("T值", response.getExamItemName());
        assertEquals(2, response.getExtractResults().size());
        assertEquals(2, response.getTraceRecords().size());
        assertEquals("APPLIED", response.getTraceRecords().get(0).getApplyStatus());
        assertEquals("NO_CHANGE", response.getTraceRecords().get(1).getApplyStatus());
        assertEquals(2, captor.getValue().getDeptInfos().get(0).getFeeItemInfos().get(0)
                .getExamItemInfos().get(0).getExamItemCheckUrls().size());
        assertEquals("b.jpg", captor.getValue().getDeptInfos().get(0).getFeeItemInfos().get(0)
                .getExamItemInfos().get(0).getExamItemCheckUrls().get(1).getExamCheckFileName());
        assertTrue(response.getExtractResults().get(0).getMatched());
    }
}
