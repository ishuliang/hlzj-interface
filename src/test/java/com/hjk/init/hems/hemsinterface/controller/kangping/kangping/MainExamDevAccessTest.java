package com.hjk.init.hems.hemsinterface.controller.kangping.kangping;

import com.hjk.init.hems.hemsinterface.HemsInterfaceApplication;
import com.hjk.init.hems.hemsinterface.config.integration.SecurityRegistry;
import com.hjk.init.hems.hemsinterface.service.shijitan.kangping.ExamDataService;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.test.web.servlet.MockMvc;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@RunWith(SpringRunner.class)
@ActiveProfiles("shijitan-dev")
@SpringBootTest(classes = HemsInterfaceApplication.class, properties = {
        "api-security.crypto-test-enabled=true", "api-token.inbound.thirdParty.required=true",
        "api-security.partners.thirdParty.outbound.crypto.enabled=true",
        "spring.datasource.tr.url=jdbc:h2:mem:shijitanDev", "spring.datasource.tr.driver-class-name=org.h2.Driver"})
@AutoConfigureMockMvc
public class MainExamDevAccessTest {
    @Autowired private MockMvc mvc;
    @Autowired private SecurityRegistry registry;
    @MockBean private ExamDataService examData;

    @Test
    public void mainExamPostsPlainJsonWhileThirdPartyUsesTokenAndSm4() throws Exception {
        mvc.perform(post("/kangping/test/queryReportNo").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk()).andExpect(content().json("[]"));
        mvc.perform(post("/kangping/test/dataEntry").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mvc.perform(post("/kangping/test/encryptMockEnvelope").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/crypto/test/third-party").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        assertThat(registry.policy("thirdParty", false).isTokenEnabled()).isTrue();
        assertThat(registry.policy("thirdParty", false).isCryptoEnabled()).isTrue();
    }
}
