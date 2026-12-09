package com.hjk.init.hems.hemsinterface.filter.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hjk.init.hems.hemsinterface.client.shijitan.kangping.KangpingClient;
import com.hjk.init.hems.hemsinterface.config.integration.IntegrationSecurityProperties;
import com.hjk.init.hems.hemsinterface.config.integration.SecurityRegistry;
import com.hjk.init.hems.hemsinterface.config.integration.IntegrationSecurityProperties.Direction;
import com.hjk.init.hems.hemsinterface.config.token.TokenProperties;
import com.hjk.init.hems.hemsinterface.controller.kangping.KangPingController;
import com.hjk.init.hems.hemsinterface.repository.crypto.RoutingSecurityStateStore;
import com.hjk.init.hems.hemsinterface.service.crypto.EnvelopeService;
import com.hjk.init.hems.hemsinterface.service.shijitan.kangping.MockCryptoService;
import com.hjk.init.hems.hemsinterface.service.shijitan.kangping.impl.ExamDataServiceImpl;
import com.hjk.init.hems.hemsinterface.service.token.OutboundTokenProvider;
import com.hjk.init.hems.hemsinterface.util.crypto.Sm4GcmCipher;
import java.time.Clock;
import java.util.*;
import org.junit.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.http.HttpMethod;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

public class EncryptedExamDataResponseTest {
    @Test
    public void mainExamQueriesThirdPartyAndReceivesFullEncryptedResultWithoutDatabase() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        IntegrationSecurityProperties config = new IntegrationSecurityProperties();
        config.setEnvironment("test");
        for (String name : Arrays.asList("mainExam", "thirdParty")) {
            IntegrationSecurityProperties.Partner partner = new IntegrationSecurityProperties.Partner();
            partner.setOperations(name.equals("mainExam")
                    ? Arrays.asList("mainExam.queryPatientExamResult", "mainExam.queryReportNo",
                            "mainExam.queryUserInfo")
                    : Collections.singletonList("thirdParty.queryPatientExamResult"));
            partner.getOutbound().setBaseUrl("http://mock-third-party");
            for (IntegrationSecurityProperties.Direction direction : Arrays.asList(partner.getInbound(), partner.getOutbound())) {
                direction.getCrypto().setEnabled(true);
                direction.getCrypto().setRandomNonce(true);
                direction.getCrypto().setKeyHex(name.equals("mainExam")
                        ? "0123456789abcdef0123456789abcdef" : "abcdef0123456789abcdef0123456789");
            }
            config.getPartners().put(name, partner);
        }
        SecurityRegistry registry = new SecurityRegistry(config, new TokenProperties());
        EnvelopeService envelopes = new EnvelopeService(new Sm4GcmCipher(), new RoutingSecurityStateStore(null), Clock.systemUTC());
        ObjectProvider<SecurityRegistry> registries = mock(ObjectProvider.class);
        ObjectProvider<EnvelopeService> envelopeProviders = mock(ObjectProvider.class);
        ObjectProvider<OutboundTokenProvider> tokens = mock(ObjectProvider.class);
        when(registries.getIfAvailable()).thenReturn(registry);
        when(envelopeProviders.getIfAvailable()).thenReturn(envelopes);
        Direction properties = new Direction();
        properties.setBaseUrl("http://mock-third-party");
        KangpingClient client = new KangpingClient(properties, false, registries, envelopeProviders, tokens, mapper);
        try {
            RestTemplate rest = (RestTemplate) ReflectionTestUtils.getField(client, "restTemplate");
            MockRestServiceServer server = MockRestServiceServer.createServer(rest);
            byte[] fixture;
            try (java.io.InputStream input = new ClassPathResource("shijitan/patient-info-response.json").getInputStream()) {
                fixture = org.springframework.util.StreamUtils.copyToByteArray(input);
            }
            byte[] thirdResponse = envelopes.encryptMockResponse(registry.policy("thirdParty", false), fixture);
            server.expect(requestTo("http://mock-third-party/open/patient/exam/result/query"))
                    .andExpect(method(HttpMethod.POST)).andExpect(request -> {
                        byte[] body = ((MockClientHttpRequest) request).getBodyAsBytes();
                        JsonNode plain = mapper.readTree(envelopes.decryptMock(registry.policy("thirdParty", true), body));
                        assertThat(plain.path("pageNum").intValue()).isEqualTo(1);
                        assertThat(plain.path("pageSize").intValue()).isEqualTo(10);
                        assertThat(plain.path("state").asText()).isEqualTo("3");
                        assertThat(plain.path("patientCodes").get(0).asText()).isEqualTo("P001");
                    }).andRespond(withSuccess(thirdResponse, MediaType.APPLICATION_JSON));
            KangPingController controller = new KangPingController(new ExamDataServiceImpl(client), mock(MockCryptoService.class));
            MockMvc initial = MockMvcBuilders.standaloneSetup(controller).build();
            WebApplicationContext context = initial.getDispatcherServlet().getWebApplicationContext();
            RequestMappingHandlerMapping mappings = context.getBean(RequestMappingHandlerMapping.class);
            InboundBindings bindings = new InboundBindings(registry, mappings);
            bindings.afterSingletonsInstantiated();
            MockMvc mvc = MockMvcBuilders.webAppContextSetup(context)
                    .addFilters(new IntegrationSecurityFilter(mappings, bindings, envelopes)).build();
            byte[] incoming = envelopes.encryptMockRequest(registry.policy("mainExam", true),
                    "{\"pageNum\":1,\"pageSize\":10,\"state\":3,\"patientCodes\":[\"P001\"]}".getBytes("UTF-8"));
            byte[] actual = mvc.perform(post("/kangping/test/dataEntry").contentType(MediaType.APPLICATION_JSON).content(incoming))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.ciphertext").exists())
                    .andReturn().getResponse().getContentAsByteArray();
            JsonNode result = mapper.readTree(envelopes.decryptMock(registry.policy("mainExam", false), actual));
            assertThat(result.path("code").asInt()).isEqualTo(200);
            assertThat(result.path("message").asText()).isEqualTo("操作成功");
            assertThat(result.at("/rsp/pageNum").asInt()).isEqualTo(1);
            assertThat(result.at("/rsp/hasMore").asBoolean()).isTrue();
            assertThat(result.at("/rsp/rows/0/orgTaskInfo/taskId").asText()).isEqualTo("T001");
            assertThat(result.at("/rsp/rows/0/deptInfos/0/deptItemCheckUrls/0/deptCheckFileUrl").asText()).isEqualTo("/dept.pdf");
            assertThat(result.at("/rsp/rows/0/deptInfos/0/summary").asText()).isEqualTo(
                    mapper.readTree(fixture).at("/rsp/rows/0/deptInfos/0/feeItemInfos/0/examItemInfos/0/examItemSummary").asText());
            server.verify();
        } finally {
            client.close();
        }
    }
    @Test
    public void disabledOutboundCryptoSendsPlainJson() throws Exception {
        IntegrationSecurityProperties config = new IntegrationSecurityProperties();
        config.setEnvironment("test");
        IntegrationSecurityProperties.Partner partner = new IntegrationSecurityProperties.Partner();
        partner.setOperations(Collections.singletonList("thirdParty.queryReportNo"));
        partner.getOutbound().setBaseUrl("http://mock-third-party");
        partner.getOutbound().getCrypto().setEnabled(false);
        config.getPartners().put("thirdParty", partner);
        assertPlainRequest(new SecurityRegistry(config, new TokenProperties()));
    }

    @Test
    public void disabledModuleAndTokenAllowPlainJson() throws Exception {
        assertPlainRequest(null);
    }

    private void assertPlainRequest(SecurityRegistry registry) throws Exception {
        ObjectProvider<SecurityRegistry> registries = mock(ObjectProvider.class);
        ObjectProvider<EnvelopeService> envelopes = mock(ObjectProvider.class);
        ObjectProvider<OutboundTokenProvider> tokens = mock(ObjectProvider.class);
        when(registries.getIfAvailable()).thenReturn(registry);
        Direction properties = new Direction();
        properties.setBaseUrl("http://mock-third-party");
        KangpingClient client = new KangpingClient(properties, false, registries, envelopes, tokens, new ObjectMapper());
        try {
            MockRestServiceServer server = MockRestServiceServer.createServer(
                    (RestTemplate) ReflectionTestUtils.getField(client, "restTemplate"));
            server.expect(requestTo("http://mock-third-party/open/patient/exam/id"))
                    .andExpect(request -> {
                        JsonNode body = new ObjectMapper().readTree(((MockClientHttpRequest) request).getBodyAsBytes());
                        assertThat(body.has("ciphertext")).isFalse();
                        assertThat(body.isObject()).isTrue();
                    }).andRespond(withSuccess("{\"code\":200,\"rsp\":[]}", MediaType.APPLICATION_JSON));
            assertThat(client.queryReportNo(new com.hjk.init.hems.hemsinterface.domain.bo.QueryPatientCodeRequest())).isNotNull();
            server.verify();
            verifyZeroInteractions(envelopes, tokens);
        } finally {
            client.close();
        }
    }

}
