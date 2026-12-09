package com.hjk.init.hems.hemsinterface.filter.integration;

import com.hjk.init.hems.hemsinterface.config.integration.IntegrationSecurityProperties;
import com.hjk.init.hems.hemsinterface.config.integration.SecurityRegistry;
import com.hjk.init.hems.hemsinterface.config.token.TokenProperties;
import com.hjk.init.hems.hemsinterface.controller.kangping.KangPingController;
import com.hjk.init.hems.hemsinterface.service.shijitan.kangping.ExamDataService;
import com.hjk.init.hems.hemsinterface.service.shijitan.kangping.MockCryptoService;
import com.hjk.init.hems.hemsinterface.service.crypto.EnvelopeService;
import com.hjk.init.hems.hemsinterface.domain.bo.SyncUserDictRequestParam;
import com.hjk.init.hems.hemsinterface.domain.bo.KangPingResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.PatientCodeResponse;
import com.hjk.init.hems.hemsinterface.domain.vo.UserDictRspVO;
import com.hjk.init.hems.hemsinterface.domain.vo.UserDictVO;
import com.hjk.init.hems.hemsinterface.repository.crypto.RoutingSecurityStateStore;
import com.hjk.init.hems.hemsinterface.util.crypto.Sm4GcmCipher;
import java.time.Clock;
import java.util.Collections;
import java.util.Arrays;
import org.junit.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.assertj.core.api.Assertions.assertThat;

/** 覆盖真实处理器绑定与响应缓冲，防止报告查询意外返回明文。 */
public class EncryptedReportResponseTest {
    @Test
    public void reportResponseUsesMainExamSharedKey() throws Exception {
        IntegrationSecurityProperties config = new IntegrationSecurityProperties();
        config.setEnvironment("test");
        IntegrationSecurityProperties.Partner partner = new IntegrationSecurityProperties.Partner();
        partner.setOperations(Arrays.asList("mainExam.queryReportNo", "mainExam.queryPatientExamResult",
                "mainExam.queryUserInfo"));
        partner.getOutbound().setBaseUrl("http://localhost");
        for (IntegrationSecurityProperties.Direction direction : new IntegrationSecurityProperties.Direction[] {
                partner.getInbound(), partner.getOutbound() }) {
            direction.getCrypto().setKeyHex("0123456789abcdef0123456789abcdef");
            direction.getCrypto().setEnabled(true);
            direction.getCrypto().setRandomNonce(true);
        }
        config.getPartners().put("mainExam", partner);
        SecurityRegistry registry = new SecurityRegistry(config, new TokenProperties());
        EnvelopeService envelopes = new EnvelopeService(new Sm4GcmCipher(),
                new RoutingSecurityStateStore(null), Clock.systemUTC());
        ExamDataService service = mock(ExamDataService.class);
        KangPingResponse<java.util.List<PatientCodeResponse>> reportResponse = new KangPingResponse<>();
        reportResponse.setCode(200);
        reportResponse.setRsp(Collections.emptyList());
        when(service.queryReportNo(any())).thenReturn(reportResponse);
        UserDictVO user = new UserDictVO();
        user.setHospitalCode("H001");
        user.setUserCode("U001");
        user.setUserName("示例医生");
        user.setState("1");
        UserDictRspVO page = new UserDictRspVO();
        page.setPageNum(1);
        page.setPageSize(20);
        page.setPageTotal("1");
        page.setRows(Collections.singletonList(user));
        KangPingResponse<UserDictRspVO> userResponse = new KangPingResponse<>();
        userResponse.setCode(200);
        userResponse.setMessage("操作成功");
        userResponse.setRsp(page);
        when(service.queryUserInfo(any(SyncUserDictRequestParam.class))).thenReturn(userResponse);
        KangPingController controller = new KangPingController(service, mock(MockCryptoService.class));
        MockMvc initial = MockMvcBuilders.standaloneSetup(controller).build();
        WebApplicationContext context = initial.getDispatcherServlet().getWebApplicationContext();
        RequestMappingHandlerMapping mappings = context.getBean(RequestMappingHandlerMapping.class);
        InboundBindings bindings = new InboundBindings(registry, mappings);
        bindings.afterSingletonsInstantiated();
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(new IntegrationSecurityFilter(mappings, bindings, envelopes)).build();
        byte[] request = envelopes.encryptMockRequest(registry.policy("mainExam", true), "{}".getBytes("UTF-8"));
        byte[] response = mvc.perform(post("/kangping/test/queryReportNo")
                .contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isOk()).andExpect(jsonPath("$.ciphertext").exists())
                .andExpect(jsonPath("$.nonce").exists()).andReturn().getResponse().getContentAsByteArray();
        String reportBody = new String(envelopes.decrypt(registry.policy("mainExam", false), response), "UTF-8");
        assertThat(reportBody).contains("\"code\":200").contains("\"rsp\":[]");
        verify(service).queryReportNo(any());

        byte[] encryptedUserRequest = envelopes.encryptMockRequest(registry.policy("mainExam", true),
                "{\"pageNum\":1,\"pageSize\":20}".getBytes("UTF-8"));
        byte[] encryptedUserResponse = mvc.perform(post("/kangping/test/userInfo")
                        .contentType(MediaType.APPLICATION_JSON).content(encryptedUserRequest))
                .andExpect(status().isOk()).andExpect(jsonPath("$.ciphertext").exists())
                .andReturn().getResponse().getContentAsByteArray();
        String userBody = new String(envelopes.decrypt(registry.policy("mainExam", false), encryptedUserResponse), "UTF-8");
        assertThat(userBody).contains("\"pageTotal\":\"1\"").contains("\"userCode\":\"U001\"");
        verify(service).queryUserInfo(any(SyncUserDictRequestParam.class));
    }
}
