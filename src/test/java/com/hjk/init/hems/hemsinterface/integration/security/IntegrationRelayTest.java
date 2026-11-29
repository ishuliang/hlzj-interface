package com.hjk.init.hems.hemsinterface.integration.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.hjk.init.hems.hemsinterface.annotation.crypto.Sm4Envelope;
import com.hjk.init.hems.hemsinterface.annotation.integration.IntegrationInbound;
import com.hjk.init.hems.hemsinterface.client.integration.PartnerClientFactory;
import com.hjk.init.hems.hemsinterface.util.integration.SecretValues;
import com.hjk.init.hems.hemsinterface.config.integration.SecurityRegistry;
import com.hjk.init.hems.hemsinterface.domain.bo.integration.DirectionPolicy;
import com.hjk.init.hems.hemsinterface.util.integration.StrictJson;
import java.util.ArrayList;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.List;
import org.junit.Test;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

public class IntegrationRelayTest {
    @Test
    public void concurrentBidirectionalRelaysKeepOriginalResponseKeysAndIndependentTokens() throws Exception {
        SecurityTestSupport support = new SecurityTestSupport();
        SimulatedPartnerTransport transport = new SimulatedPartnerTransport(support);
        try (IntegrationMvcTest.Harness harness = new IntegrationMvcTest.Harness(support, new Relay(transport.factory()))) {
            ExecutorService executor = Executors.newFixedThreadPool(6);
            try {
                List<Callable<JsonNode>> calls = new ArrayList<>();
                for (int index = 0; index < 12; index++) {
                    String partner = index % 2 == 0 ? "mainExam" : "thirdParty";
                    calls.add(() -> invoke(support, harness, partner));
                }
                for (Future<JsonNode> result : executor.invokeAll(calls)) {
                    assertThat(result.get().path("value").asText()).isEqualTo("中文");
                }
            } finally {
                executor.shutdownNow();
            }
        }
        assertThat(transport.tokenCalls.get("mainExam").get()).isEqualTo(1);
        assertThat(transport.tokenCalls.get("thirdParty").get()).isEqualTo(1);
    }

    @Test
    public void mixedSwitchRelaysDoNotAddOrLoseEnvelopes() throws Exception {
        SecurityTestSupport support = new SecurityTestSupport();
        support.properties.getPartners().get("mainExam").getInbound().getCrypto().setEnabled(false);
        support.properties.getPartners().get("thirdParty").getInbound().getToken().setEnabled(false);
        support.properties.getPartners().get("mainExam").getOutbound().getCrypto().setEnabled(false);
        support.registry = new SecurityRegistry(support.properties);
        SimulatedPartnerTransport transport = new SimulatedPartnerTransport(support);
        try (IntegrationMvcTest.Harness harness = new IntegrationMvcTest.Harness(support, new Relay(transport.factory()))) {
            assertThat(invoke(support, harness, "mainExam").path("value").asText()).isEqualTo("中文");
            assertThat(invoke(support, harness, "thirdParty").path("value").asText()).isEqualTo("中文");
        }
    }

    private JsonNode invoke(SecurityTestSupport support, IntegrationMvcTest.Harness harness, String partner) throws Exception {
        DirectionPolicy policy = support.registry.policy(partner, true);
        byte[] body = SecretValues.utf8("{\"value\":\"中文\",\"nested\":[null,1]}");
        if (policy.isCryptoEnabled()) {
            body = support.envelopes.encrypt(support.peer(policy), body);
        }
        org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request = post("/relay/" + partner)
                .contentType("application/json").content(body);
        if (support.properties.isEnabled()) {
            request.header("Authorization", "Bearer " + support.token(partner));
        }
        MvcResult result = harness.mvc.perform(request).andReturn();
        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        byte[] returned = result.getResponse().getContentAsByteArray();
        if (policy.isCryptoEnabled()) {
            returned = support.envelopes.decrypt(support.peer(policy), returned);
        }
        return StrictJson.read(returned);
    }

    @RestController
    public static class Relay {
        private final PartnerClientFactory factory;
        Relay(PartnerClientFactory factory) { this.factory = factory; }
        @PostMapping("/relay/mainExam") @IntegrationInbound(partner = "mainExam", operation = "mainExam.query")
        @Sm4Envelope
        public JsonNode main(@RequestBody JsonNode body) {
            return factory.bind("thirdParty", "thirdParty.query", "/query", true, true, true).post(body);
        }
        @PostMapping("/relay/thirdParty") @IntegrationInbound(partner = "thirdParty", operation = "thirdParty.query")
        @Sm4Envelope
        public JsonNode third(@RequestBody JsonNode body) {
            return factory.bind("mainExam", "mainExam.query", "/query", true, true, true).post(body);
        }
    }
}
