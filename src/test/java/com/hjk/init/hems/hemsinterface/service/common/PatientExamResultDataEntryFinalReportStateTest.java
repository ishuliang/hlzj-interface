package com.hjk.init.hems.hemsinterface.service.common;

import com.hjk.init.hems.hemsinterface.domain.bo.QueryPatientCodeRequest;
import com.hjk.init.hems.hemsinterface.mapper.wj.common.SyncExamDataMapper;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class PatientExamResultDataEntryFinalReportStateTest {

    @Test
    public void executeFinalReportShouldPullStatesSixEightAndNine() {
        SyncExamDataMapper syncExamDataMapper = mock(SyncExamDataMapper.class);
        when(syncExamDataMapper.queryPatientCodes(any(QueryPatientCodeRequest.class)))
                .thenReturn(Collections.emptyList());

        PatientExamResultDataEntry dataEntry = new PatientExamResultDataEntry();
        ReflectionTestUtils.setField(dataEntry, "syncExamDataMapper", syncExamDataMapper);

        dataEntry.executeFinalReport();

        ArgumentCaptor<QueryPatientCodeRequest> requestCaptor =
                ArgumentCaptor.forClass(QueryPatientCodeRequest.class);
        verify(syncExamDataMapper, times(3)).queryPatientCodes(requestCaptor.capture());
        List<Integer> states = requestCaptor.getAllValues().stream()
                .map(QueryPatientCodeRequest::getState)
                .collect(Collectors.toList());
        assertEquals(java.util.Arrays.asList(6, 8, 9), states);
    }
}
