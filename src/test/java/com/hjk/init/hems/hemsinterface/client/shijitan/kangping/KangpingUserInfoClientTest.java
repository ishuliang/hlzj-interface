package com.hjk.init.hems.hemsinterface.client.shijitan.kangping;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hjk.init.hems.hemsinterface.config.integration.IntegrationSecurityProperties;
import com.hjk.init.hems.hemsinterface.config.integration.SecurityRegistry;
import com.hjk.init.hems.hemsinterface.config.token.TokenProperties;
import com.hjk.init.hems.hemsinterface.domain.bo.SyncUserDictRequestParam;
import com.hjk.init.hems.hemsinterface.domain.bo.KangPingResponse;
import com.hjk.init.hems.hemsinterface.domain.vo.UserDictRspVO;
import com.hjk.init.hems.hemsinterface.service.crypto.EnvelopeService;
import com.hjk.init.hems.hemsinterface.service.token.OutboundTokenProvider;
import java.util.Collections;
import org.junit.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

public class KangpingUserInfoClientTest {
    @Test
    public void postsPageToUserDictionaryEndpointAndMapsResponse() throws Exception {
        IntegrationSecurityProperties config = new IntegrationSecurityProperties();
        IntegrationSecurityProperties.Partner partner = new IntegrationSecurityProperties.Partner();
        partner.setOperations(Collections.singletonList("thirdParty.queryUserInfo"));
        partner.getOutbound().setBaseUrl("http://mock-third-party");
        config.getPartners().put("thirdParty", partner);
        SecurityRegistry registry = new SecurityRegistry(config, new TokenProperties());

        ObjectProvider<SecurityRegistry> registries = mock(ObjectProvider.class);
        ObjectProvider<EnvelopeService> envelopes = mock(ObjectProvider.class);
        ObjectProvider<OutboundTokenProvider> tokens = mock(ObjectProvider.class);
        when(registries.getIfAvailable()).thenReturn(registry);
        IntegrationSecurityProperties.Direction direction = partner.getOutbound();
        KangpingClient client = new KangpingClient(direction, false, registries, envelopes, tokens, new ObjectMapper());
        try {
            RestTemplate restTemplate = (RestTemplate) ReflectionTestUtils.getField(client, "restTemplate");
            MockRestServiceServer server = MockRestServiceServer.createServer(restTemplate);
            server.expect(requestTo("http://mock-third-party/open/dict/user"))
                    .andExpect(method(HttpMethod.POST))
                    .andExpect(request -> {
                        JsonNode body = new ObjectMapper().readTree(((MockClientHttpRequest) request).getBodyAsBytes());
                        assertThat(body.path("pageNum").asInt()).isEqualTo(2);
                        assertThat(body.path("pageSize").asInt()).isEqualTo(20);
                    })
                    .andRespond(withSuccess("{\"code\":200,\"message\":\"操作成功\",\"rsp\":{"
                            + "\"pageNum\":2,\"pageSize\":20,\"pageTotal\":\"1\",\"rows\":["
                            + "{\"hospitalCode\":\"H001\",\"userCode\":\"U001\","
                            + "\"userName\":\"示例医生\",\"state\":\"1\"}]}}", MediaType.APPLICATION_JSON));

            SyncUserDictRequestParam request = new SyncUserDictRequestParam();
            request.setPageNum(2);
            request.setPageSize(20);
            KangPingResponse<UserDictRspVO> response = client.queryUserInfo(request);

            assertThat(response.getCode()).isEqualTo(200);
            assertThat(response.getRsp().getPageNum()).isEqualTo(2);
            assertThat(response.getRsp().getRows()).hasSize(1);
            assertThat(response.getRsp().getRows().get(0).getUserCode()).isEqualTo("U001");
            server.verify();
        } finally {
            client.close();
        }
    }
}
