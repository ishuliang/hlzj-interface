package com.hjk.init.hems.hemsinterface.service.common;

import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewExamData;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatient;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocapatientMapper;
import com.hjk.init.hems.hemsinterface.mapper.wj.common.SyncExamDataMapper;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class PatientExamResultDataEntryCompensationTest {

    @Mock
    private VocapatientMapper vocapatientMapper;

    @Mock
    private SyncExamDataMapper syncExamDataMapper;

    private PatientExamResultDataEntry service;

    @Before
    public void setUp() {
        service = new PatientExamResultDataEntry();
        ReflectionTestUtils.setField(service, "vocapatientMapper", vocapatientMapper);
        ReflectionTestUtils.setField(service, "syncExamDataMapper", syncExamDataMapper);
    }

    @Test
    public void compensateOrgGroupCheckFinishTimeShouldUpdateTrByWjPatientCodeData() {
        ReportViewExamData wjData = new ReportViewExamData();
        wjData.setPatientCode("P001");
        wjData.setOrgName("光谷体检中心");
        wjData.setGroupName("A组");
        wjData.setCheckFinishTime("2026-06-12 10:20:30");
        when(syncExamDataMapper.queryPatientOrgGroupCheckFinishTimeByPatientCodes(anyList()))
                .thenReturn(Arrays.asList(wjData));
        when(vocapatientMapper.updateOrgGroupCheckFinishTimeByPatientCode(wjData)).thenReturn(1);

        PatientExamResultDataEntry.PatientCompensationResult result =
                service.compensatePatientOrgGroupCheckFinishTime(Arrays.asList("P001", "P002"));

        assertEquals(2, result.getTotalCount());
        assertEquals(1, result.getMatchedCount());
        assertEquals(1, result.getUpdatedCount());
        assertEquals(1, result.getUnmatchedCount());

        ArgumentCaptor<ReportViewExamData> captor = ArgumentCaptor.forClass(ReportViewExamData.class);
        verify(vocapatientMapper).updateOrgGroupCheckFinishTimeByPatientCode(captor.capture());
        assertEquals("P001", captor.getValue().getPatientCode());
        assertEquals("光谷体检中心", captor.getValue().getOrgName());
        assertEquals("A组", captor.getValue().getGroupName());
        assertEquals("2026-06-12 10:20:30", captor.getValue().getCheckFinishTime());
    }

    @Test
    public void compensateOrgGroupCheckFinishTimeShouldReadTrPatientCodesWhenRequestIsEmpty() {
        VocaPatient patient = new VocaPatient();
        patient.setPatientCode("P003");
        when(vocapatientMapper.listPatientCodesForOrgGroupCheckFinishTimeCompensation())
                .thenReturn(Arrays.asList(patient));
        when(syncExamDataMapper.queryPatientOrgGroupCheckFinishTimeByPatientCodes(anyList()))
                .thenReturn(Arrays.<ReportViewExamData>asList());

        PatientExamResultDataEntry.PatientCompensationResult result =
                service.compensatePatientOrgGroupCheckFinishTime(null);

        assertEquals(1, result.getTotalCount());
        assertEquals(0, result.getMatchedCount());
        assertEquals(0, result.getUpdatedCount());
        assertEquals(1, result.getUnmatchedCount());

        ArgumentCaptor<List> captor = ArgumentCaptor.forClass(List.class);
        verify(syncExamDataMapper).queryPatientOrgGroupCheckFinishTimeByPatientCodes(captor.capture());
        assertEquals("P003", captor.getValue().get(0));
    }
}
