package com.hjk.init.hems.hemsinterface.service.shijitan.kangping;

import com.hjk.init.hems.hemsinterface.domain.bo.*;
import java.time.LocalDate;
import java.util.*;
import org.junit.Test;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.assertThat;

public class KangpingReportPullTest {
    @Test
    public void listsEachDayAndRequestsOnlyOneMatchingReportAtATime() {
        ExamDataService api = mock(ExamDataService.class);
        KangpingReportWriter writer = mock(KangpingReportWriter.class);
        List<String> days = new ArrayList<>();
        when(api.queryReportNo(any())).thenAnswer(call -> {
            QueryPatientCodeRequest q = call.getArgument(0);
            days.add(q.getStartDate());
            assertThat(q.getState()).isEqualTo(0);
            assertThat(q.getEndDate()).endsWith("23:59:59");
            if (!q.getStartDate().equals("2026-12-02 00:00:00")) return reportResponse(Collections.emptyList());
            List<PatientCodeResponse> values = new ArrayList<>();
            for (int i = 0; i < 22; i++) {
                PatientCodeResponse row = new PatientCodeResponse();
                row.setPatientCode("P" + i % 21);
                values.add(row);
            }
            return reportResponse(values);
        });
        List<String> requested = new ArrayList<>();
        when(api.getPatientInfoRequestList(any())).thenAnswer(call -> {
            QueryPatientExamDataRequest q = call.getArgument(0);
            assertThat(q.getState()).isEqualTo(0);
            assertThat(q.getPatientCodes()).hasSize(1);
            String code = q.getPatientCodes().get(0);
            requested.add(code);
            if (code.equals("P0")) throw new IllegalStateException("simulated upstream error");
            PatientInfoRequest patient = new PatientInfoRequest();
            patient.setPatientCode(code.equals("P1") ? "WRONG" : code);
            PatientInfoDataResponse result = new PatientInfoDataResponse();
            result.setRows(Collections.singletonList(patient));
            return result;
        });
        new KangpingReportPullService(api, writer).pull(LocalDate.of(2026, 12, 8));
        assertThat(days).hasSize(21).doesNotHaveDuplicates().contains("2026-11-18 00:00:00");
        assertThat(requested).hasSize(21).doesNotHaveDuplicates();
        verify(writer, times(19)).save(any(), eq(5));
        verify(writer, never()).save(argThat(p -> p.getPatientCode().equals("WRONG")), anyInt());
    }
    @Test
    public void timeRangeKeepsExactBoundaryTimesAcrossDays() {
        ExamDataService api = mock(ExamDataService.class);
        KangpingReportPullService service = new KangpingReportPullService(api, mock(KangpingReportWriter.class));
        service.pull("2026-12-01 08:15:00", "2026-12-02 17:45:00", 3);
        org.mockito.ArgumentCaptor<QueryPatientCodeRequest> captor =
                org.mockito.ArgumentCaptor.forClass(QueryPatientCodeRequest.class);
        verify(api, times(2)).queryReportNo(captor.capture());
        assertThat(captor.getAllValues()).extracting(QueryPatientCodeRequest::getStartDate)
                .containsExactly("2026-12-02 00:00:00", "2026-12-01 08:15:00");
        assertThat(captor.getAllValues()).extracting(QueryPatientCodeRequest::getEndDate)
                .containsExactly("2026-12-02 17:45:00", "2026-12-01 23:59:59");
        assertThat(captor.getAllValues()).extracting(QueryPatientCodeRequest::getState)
                .containsExactly(3, 3);
    }

    @Test
    public void timeRangeWithStateStillPullsAndSavesMatchingReport() {
        ExamDataService api = mock(ExamDataService.class);
        KangpingReportWriter writer = mock(KangpingReportWriter.class);
        PatientCodeResponse code = new PatientCodeResponse();
        code.setPatientCode("P001");
        when(api.queryReportNo(any())).thenReturn(reportResponse(Collections.singletonList(code)));
        PatientInfoRequest patient = new PatientInfoRequest();
        patient.setPatientCode("P001");
        PatientInfoDataResponse response = new PatientInfoDataResponse();
        response.setRows(Collections.singletonList(patient));
        when(api.getPatientInfoRequestList(any())).thenReturn(response);

        new KangpingReportPullService(api, writer).pull("2020-01-01", "2020-01-01", 2);

        verify(api).queryReportNo(argThat(request -> Integer.valueOf(2).equals(request.getState())));
        verify(api).getPatientInfoRequestList(argThat(request ->
                Integer.valueOf(0).equals(request.getState()) && request.getPatientCodes().equals(Collections.singletonList("P001"))));
        verify(writer).save(patient, 6);
    }

    @Test
    public void queriesWithBusinessStateAndMapsDatabasePatientState() {
        ExamDataService api = mock(ExamDataService.class);
        KangpingReportWriter writer = mock(KangpingReportWriter.class);
        KangpingReportPullService service = new KangpingReportPullService(api, writer);
        PatientCodeResponse code = new PatientCodeResponse();
        code.setPatientCode("P001");
        when(api.queryReportNo(any())).thenReturn(reportResponse(Collections.singletonList(code)));
        PatientInfoRequest patient = new PatientInfoRequest();
        patient.setPatientCode("P001");
        PatientInfoDataResponse detail = new PatientInfoDataResponse();
        detail.setRows(Collections.singletonList(patient));
        when(api.getPatientInfoRequestList(any())).thenReturn(detail);
        int[] requestStates = {1, 2, 3, 5};
        int[] databaseStates = {5, 6, 8, 3};

        for (int index = 0; index < requestStates.length; index++) {
            service.pull("2020-01-01", "2020-01-01", requestStates[index]);
        }
        service.pull("2020-01-01", "2020-01-01", null);

        org.mockito.ArgumentCaptor<QueryPatientCodeRequest> captor =
                org.mockito.ArgumentCaptor.forClass(QueryPatientCodeRequest.class);
        verify(api, times(5)).queryReportNo(captor.capture());
        assertThat(captor.getAllValues()).extracting(QueryPatientCodeRequest::getState)
                .containsExactly(1, 2, 3, 5, 1);
        verify(api, times(5)).getPatientInfoRequestList(argThat(request -> Integer.valueOf(0).equals(request.getState())));
        org.mockito.ArgumentCaptor<Integer> patientStateCaptor = org.mockito.ArgumentCaptor.forClass(Integer.class);
        verify(writer, times(5)).save(eq(patient), patientStateCaptor.capture());
        assertThat(patientStateCaptor.getAllValues()).containsExactly(5, 6, 8, 3, 5);
    }

    private KangPingResponse<List<PatientCodeResponse>> reportResponse(List<PatientCodeResponse> rows) {
        KangPingResponse<List<PatientCodeResponse>> response = new KangPingResponse<>();
        response.setCode(200);
        response.setRsp(rows);
        return response;
    }

}
