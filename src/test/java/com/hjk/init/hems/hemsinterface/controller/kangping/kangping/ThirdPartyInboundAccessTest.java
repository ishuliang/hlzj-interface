package com.hjk.init.hems.hemsinterface.controller.kangping;

import com.hjk.init.hems.hemsinterface.HemsInterfaceApplication;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@RunWith(SpringRunner.class)
@ActiveProfiles("shijitan-dev")
@SpringBootTest(classes = HemsInterfaceApplication.class, properties = {
        "spring.datasource.tr.url=${TR_TEST_DB_URL}", "spring.datasource.tr.username=${TR_TEST_DB_USERNAME}",
        "spring.datasource.tr.password=${TR_TEST_DB_PASSWORD}",
        "spring.datasource.tr.driver-class-name=com.p6spy.engine.spy.P6SpyDriver",
        "api-security.crypto-test-enabled=true", "api-security.partners.thirdParty.inbound.crypto.enabled=false",
        "api-token.inbound.thirdParty.required=false", "api-token.inbound.mainExam.required=true"})
@AutoConfigureMockMvc
public class ThirdPartyInboundAccessTest {
    @Autowired private MockMvc mvc;

    @Test
    public void thirdPartyCanCallWithoutTokenWhileMainExamRequiresIt() throws Exception {
        mvc.perform(post("/api/crypto/test/third-party").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk()).andExpect(content().json("{}"));
        mvc.perform(post("/kangping/test/queryReportNo").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }
}
