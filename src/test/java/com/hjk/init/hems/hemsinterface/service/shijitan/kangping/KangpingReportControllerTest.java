package com.hjk.init.hems.hemsinterface.service.shijitan.kangping;

import com.hjk.init.hems.hemsinterface.controller.kangping.KangPingSyncController;
import com.hjk.init.hems.hemsinterface.domain.bo.QueryPatientCodeRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.KangPingResponse;
import java.util.Collections;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class KangpingReportControllerTest {
    @Test
    public void manualEndpointsDelegatePatientAndTimeRangeWithoutSecurityAnnotations() throws Exception {
        KangpingReportPullService service = mock(KangpingReportPullService.class);
        KangPingSyncController controller = new KangPingSyncController(service);
        com.hjk.init.hems.hemsinterface.domain.bo.KangPingResponse<String> patientResponse =
                controller.pullByPatientCode("P001");
        KangpingReportRangeRequest range = new KangpingReportRangeRequest();
        range.setStartTime("2026-12-01 08:00:00");
        range.setEndTime("2026-12-02 18:00:00");
        range.setState(2);
        com.hjk.init.hems.hemsinterface.domain.bo.KangPingResponse<Void> rangeResponse =
                controller.pullByTimeRange(range);
        verify(service).pullByPatientCode("P001");
        verify(service).pull(range.getStartTime(), range.getEndTime(), 2);
        assertThat(patientResponse.getCode()).isEqualTo(200);
        assertThat(patientResponse.getRsp()).isEqualTo("P001");
        assertThat(rangeResponse.getCode()).isEqualTo(200);
        assertThat(rangeResponse.getRsp()).isNull();
        assertThat(KangPingSyncController.class.getDeclaredMethods())
                .filteredOn(m -> m.getName().startsWith("pullBy"))
                .allSatisfy(m -> assertThat(m.getAnnotation(org.springframework.security.access.prepost.PreAuthorize.class)).isNull());
        assertThat(KangPingSyncController.class.getAnnotation(org.springframework.context.annotation.Profile.class).value())
                .contains("shijitan", "shijitan-dev");
        assertThat(com.hjk.init.hems.hemsinterface.task.shijitan.KangpingReportTask.class
                .getMethod("pullReport").getAnnotation(Scheduled.class)).isNotNull();
    }

    @Test
    public void timeRangeJsonForwardsStateAndDefaultsMissingOrNullState() throws Exception {
        ExamDataService api = mock(ExamDataService.class);
        when(api.queryReportNo(any())).thenReturn(response(Collections.emptyList()));
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new KangPingSyncController(
                new KangpingReportPullService(api, mock(KangpingReportWriter.class)))).build();
        String dates = "\"startTime\":\"2020-01-01\",\"endTime\":\"2020-01-02\"";

        mvc.perform(post("/kangping/sync/pullReport/byTimeRange")
                .contentType(MediaType.APPLICATION_JSON).content("{" + dates + ",\"state\":2}"))
                .andExpect(status().isOk());
        mvc.perform(post("/kangping/sync/pullReport/byTimeRange")
                .contentType(MediaType.APPLICATION_JSON).content("{" + dates + "}"))
                .andExpect(status().isOk());
        mvc.perform(post("/kangping/sync/pullReport/byTimeRange")
                .contentType(MediaType.APPLICATION_JSON).content("{" + dates + ",\"state\":null}"))
                .andExpect(status().isOk());

        ArgumentCaptor<QueryPatientCodeRequest> captor = ArgumentCaptor.forClass(QueryPatientCodeRequest.class);
        verify(api, times(6)).queryReportNo(captor.capture());
        assertThat(captor.getAllValues()).extracting(QueryPatientCodeRequest::getState)
                .containsExactly(2, 2, 1, 1, 1, 1);
    }

    private KangPingResponse<java.util.List<com.hjk.init.hems.hemsinterface.domain.bo.PatientCodeResponse>> response(
            java.util.List<com.hjk.init.hems.hemsinterface.domain.bo.PatientCodeResponse> rows) {
        KangPingResponse<java.util.List<com.hjk.init.hems.hemsinterface.domain.bo.PatientCodeResponse>> response =
                new KangPingResponse<>();
        response.setCode(200);
        response.setRsp(rows);
        return response;
    }
}
