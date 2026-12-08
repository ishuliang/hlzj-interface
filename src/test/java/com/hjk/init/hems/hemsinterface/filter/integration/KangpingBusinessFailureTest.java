package com.hjk.init.hems.hemsinterface.filter.integration;

import com.hjk.init.hems.hemsinterface.client.shijitan.kangping.KangpingClient;
import com.hjk.init.hems.hemsinterface.controller.kangping.kangping.ExamIntegrationController;
import com.hjk.init.hems.hemsinterface.controller.kangping.kangping.KangpingExceptionHandler;
import com.hjk.init.hems.hemsinterface.domain.bo.ThirdApiResponse;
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
    public void bothQueriesMapPartnerFailureToNumericZeroAndPreserveMessage() throws Exception {
        KangpingClient client = mock(KangpingClient.class);
        when(client.queryReportNo(any())).thenReturn(failure(400));
        when(client.getPatientInfoRequestList(any())).thenReturn(failure(503));
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new ExamIntegrationController(new ExamDataServiceImpl(client), null))
                .setControllerAdvice(new KangpingExceptionHandler()).build();
        for (String path : new String[]{"queryReportNo", "dataEntry"}) {
            mvc.perform(post("/kangping/test/" + path).contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isBadGateway()).andExpect(jsonPath("$.code").isNumber())
                    .andExpect(jsonPath("$.code").value(0)).andExpect(jsonPath("$.message").value("接口处理失败！"));
        }
    }

    private static <T> ThirdApiResponse<T> failure(int code) {
        ThirdApiResponse<T> response = new ThirdApiResponse<>();
        response.setCode(code);
        response.setMessage("接口处理失败！");
        return response;
    }
}
