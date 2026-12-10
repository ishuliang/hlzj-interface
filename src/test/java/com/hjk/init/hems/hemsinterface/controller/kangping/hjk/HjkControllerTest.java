package com.hjk.init.hems.hemsinterface.controller.kangping.hjk;

import com.hjk.init.hems.hemsinterface.client.shijitan.sms.SmsClient;
import com.hjk.init.hems.hemsinterface.common.Constants;
import com.hjk.init.hems.hemsinterface.config.integration.IntegrationSecurityProperties;
import com.hjk.init.hems.hemsinterface.dto.sms.SendSmsRequest;
import com.hjk.init.hems.hemsinterface.dto.sms.SendSmsResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hjk.init.hems.hemsinterface.HemsInterfaceApplication;
import org.springframework.test.context.ActiveProfiles;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyZeroInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@RunWith(SpringRunner.class)
@ActiveProfiles("shijitan")
@SpringBootTest(classes = HemsInterfaceApplication.class, properties = {
        "spring.datasource.tr.url=${TR_TEST_DB_URL}",
        "spring.datasource.tr.username=${TR_TEST_DB_USERNAME}", "spring.datasource.tr.password=${TR_TEST_DB_PASSWORD}",
        "api-token.inbound.mainExam.required=true",
        "spring.datasource.tr.driver-class-name=com.p6spy.engine.spy.P6SpyDriver",
        "api-security.partners.thirdParty.outbound.base-url=http://third-party.test/prefix",
        "sms.signature=腾飞科技",
        "SHIJITAN_JWT_SIGNING_KEY=01234567890123456789012345678901",
        "SHIJITAN_SM4_KEY=0123456789abcdef0123456789abcdef",
        "SHIJITAN_HL_CLIENT_SECRET=test-hl-secret", "SHIJITAN_TR_CLIENT_SECRET=test-tr-secret"})
@AutoConfigureMockMvc
public class HjkControllerTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private org.apache.ibatis.session.SqlSessionFactory trSqlSessionFactory;

    @Autowired
    private IntegrationSecurityProperties.Direction thirdPartyOutboundSettings;

    @Test
    public void bindsThirdPartyEndpointAndTimeouts() {
        assertThat(thirdPartyOutboundSettings.getBaseUrl()).isEqualTo("http://third-party.test/prefix");
        assertThat(thirdPartyOutboundSettings.getConnectTimeoutMillis()).isEqualTo(5000);
        assertThat(thirdPartyOutboundSettings.getReadTimeoutMillis()).isEqualTo(60000);
    }

    @Test
    public void excludesReportImportSqlFromTheHospitalSessionFactory() {
        assertThat(trSqlSessionFactory.getConfiguration().hasStatement(
                "com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpVocaPatientMapper.findKangpingPatientId")).isTrue();
        assertThat(trSqlSessionFactory.getConfiguration().hasStatement(
                "com.hjk.shijitan.mapper.tr.DictUserMapper.queryDictUserByThirdIdUser")).isFalse();
    }

    @MockBean
    private SmsClient client;

    @Test
    public void issuesJwtAndUsesItToEncryptAMockEnvelope() throws Exception {
        String response = mvc.perform(post(Constants.TOKEN_ENDPOINT).contentType(MediaType.APPLICATION_JSON)
                .content("{\"grant_type\":\"client_credentials\",\"client_id\":\"sjt_tr\","
                        + "\"client_secret\":\"test-tr-secret\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String token = new ObjectMapper().readTree(response).get("access_token").asText();
        mvc.perform(post("/kangping/test/encryptMockEnvelope").header("Authorization", "Bearer " + token)
                .param("partner", "thirdParty")
                .contentType(MediaType.APPLICATION_JSON).content("{\"pageNum\":1}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.alg").value("SM4-GCM"))
                .andExpect(jsonPath("$.tag").isNotEmpty());
        mvc.perform(post("/kangping/test/queryReportNo").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    public void allowsSmsStatusCallbackWithoutToken() throws Exception {
        mvc.perform(post(Constants.OPEN_SMS).contentType(MediaType.APPLICATION_XML)
                        .content("<returnsms/>"))
                .andExpect(status().isOk()).andExpect(content().string("1"));
        mvc.perform(get(Constants.OPEN_SMS)).andExpect(status().isUnauthorized());
    }

    @Test
    public void allowsSmsPostWithoutTokenAndReturnsHjkResponse() throws Exception {
        SendSmsResponse response = new SendSmsResponse();
        response.setReturnstatus("Success");
        response.setTaskId("1504080852350206");
        when(client.send(any(SendSmsRequest.class))).thenReturn(response);

        mvc.perform(post(Constants.HJK).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"BusinessMethod\":\"Message\",\"BusinessCode\":\"12345\",\"DepartType\":\"01\","
                                + "\"data\":{\"patientName\":\"体检人名称\","
                                + "\"phone\":\"15802370086\",\"content\":\"请及时完成上报。\"}}"))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"code\":\"200\",\"message\":\"成功\",\"alertMsg\":\"\","
                        + "\"rsp\":{\"returnstatus\":\"Success\",\"taskID\":\"1504080852350206\"}}", true));
        ArgumentCaptor<SendSmsRequest> sent = ArgumentCaptor.forClass(SendSmsRequest.class);
        verify(client).send(sent.capture());
        assertThat(sent.getValue().getMobile()).isEqualTo("15802370086");
        assertThat(sent.getValue().getContent()).isEqualTo("请及时完成上报。【腾飞科技】");
        assertThat(sent.getValue().getSendTime()).isNull();
    }

    @Test
    public void returnsBadGatewayWhenSmsPlatformRejectsSend() throws Exception {
        SendSmsResponse response = new SendSmsResponse();
        response.setMessage("账户余额不足");
        when(client.send(any(SendSmsRequest.class))).thenReturn(response);

        for (String failedStatus : new String[]{"Fail", "Faild"}) {
            response.setReturnstatus(failedStatus);
            mvc.perform(post(Constants.HJK).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"BusinessMethod\":\"Message\",\"data\":{\"phone\":\"15802370086\","
                                    + "\"content\":\"请及时完成上报。\"}}"))
                    .andExpect(status().isBadGateway())
                    .andExpect(jsonPath("$.code").value("-1"))
                    .andExpect(jsonPath("$.message").value("账户余额不足"))
                    .andExpect(jsonPath("$.rsp.returnstatus").value(failedStatus))
                    .andExpect(jsonPath("$.alertMsg").value(""));
        }
    }

    @Test
    public void rejectsInvalidSmsAndKeepsTokenRequiredOnOtherRoutes() throws Exception {
        mvc.perform(post(Constants.HJK).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("BusinessMethod 不能为空"));
        mvc.perform(post(Constants.HJK).header("Authorization", "Bearer invalid token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"BusinessMethod\":\"Other\",\"data\":[{\"recordId\":12345}]}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("400"))
                .andExpect(jsonPath("$.message").value("不支持的 BusinessMethod"));
        mvc.perform(post(Constants.HJK).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"BusinessMethod\":\"Message\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("400"));
        mvc.perform(post(Constants.HJK).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"BusinessMethod\":\"Message\",\"data\":{\"phone\":[\"15802370086\"]}}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("400"));
        mvc.perform(post(Constants.HJK).contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(content().json("{\"code\":\"400\",\"message\":\"请求体必须是有效的 JSON 对象\","
                        + "\"rsp\":\"\",\"alertMsg\":\"\"}", true));
        mvc.perform(get(Constants.HJK)).andExpect(status().isUnauthorized());
        mvc.perform(post("/HLOpenApi/Other")).andExpect(status().isUnauthorized());
        verifyZeroInteractions(client);
    }
}
