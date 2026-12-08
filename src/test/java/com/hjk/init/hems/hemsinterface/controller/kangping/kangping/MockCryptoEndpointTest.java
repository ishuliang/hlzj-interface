package com.hjk.init.hems.hemsinterface.controller.kangping.kangping;

import com.fasterxml.jackson.databind.JsonNode;
import com.hjk.init.hems.hemsinterface.service.shijitan.kangping.ExamDataService;
import com.hjk.init.hems.hemsinterface.service.shijitan.kangping.MockCryptoService;
import com.hjk.init.hems.hemsinterface.util.integration.StrictJson;
import org.junit.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

public class MockCryptoEndpointTest {
    @Test
    public void defaultsAndExplicitDirectionReturnUnwrappedJson() throws Exception {
        MockCryptoService crypto = mock(MockCryptoService.class);
        JsonNode body = StrictJson.MAPPER.readTree("{\"state\":3}");
        when(crypto.encrypt("mainExam", "request", body)).thenReturn(body);
        when(crypto.encrypt("thirdParty", "response", body)).thenReturn(body);
        MockMvc mvc = MockMvcBuilders.standaloneSetup(
                new ExamIntegrationController(mock(ExamDataService.class), crypto)).build();
        mvc.perform(post("/kangping/test/encryptMockEnvelope").contentType(MediaType.APPLICATION_JSON)
                .content(body.toString())).andExpect(status().isOk()).andExpect(jsonPath("$.state").value(3))
                .andExpect(header().string("Cache-Control", "no-store"));
        mvc.perform(post("/kangping/test/encryptMockEnvelope").param("partner", "thirdParty")
                .param("direction", "response").contentType(MediaType.APPLICATION_JSON).content(body.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.state").value(3));
        verify(crypto).encrypt("mainExam", "request", body);
        verify(crypto).encrypt("thirdParty", "response", body);
    }
}
