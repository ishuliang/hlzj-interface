package com.hjk.init.hems.hemsinterface.filter.integration;

import com.hjk.init.hems.hemsinterface.client.shijitan.kangping.KangpingClient;
import com.hjk.init.hems.hemsinterface.controller.kangping.KangPingController;
import com.hjk.init.hems.hemsinterface.controller.kangping.KangPingExceptionHandler;
import com.hjk.init.hems.hemsinterface.domain.bo.KangPingResponse;
import com.hjk.init.hems.hemsinterface.service.shijitan.kangping.impl.ExamDataServiceImpl;
import org.junit.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

public class KangpingBusinessFailureTest {
    @Test
    public void queriesMapPartnerFailureToNumericZeroAndPreserveMessage() throws Exception {
        KangpingClient client = mock(KangpingClient.class);
        when(client.queryReportNo(any())).thenReturn(failure(400));
        when(client.getPatientInfoRequestList(any())).thenReturn(failure(503));
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new KangPingController(new ExamDataServiceImpl(client), null))
                .setControllerAdvice(new KangPingExceptionHandler()).build();
        for (String path : new String[]{"queryReportNo", "dataEntry"}) {
            mvc.perform(post("/kangping/test/" + path).contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isBadGateway()).andExpect(jsonPath("$.code").isNumber())
                    .andExpect(jsonPath("$.code").value(0)).andExpect(jsonPath("$.message").value("接口处理失败！"));
        }
    }

    @Test
    public void invalidReportQueryUsesIntegerCode() throws Exception {
        KangpingClient client = mock(KangpingClient.class);
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new KangPingController(
                new ExamDataServiceImpl(client), null)).setControllerAdvice(new KangPingExceptionHandler()).build();

        mvc.perform(post("/kangping/test/queryReportNo").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").isNumber())
                .andExpect(jsonPath("$.code").value(400));
    }

    private static <T> KangPingResponse<T> failure(int code) {
        KangPingResponse<T> response = new KangPingResponse<>();
        response.setCode(code);
        response.setMessage("接口处理失败！");
        return response;
    }
}
