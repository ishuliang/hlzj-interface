package com.hjk.init.hems.hemsinterface.integration.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.hjk.init.hems.hemsinterface.client.integration.PartnerClientFactory;
import com.hjk.init.hems.hemsinterface.config.integration.IntegrationSecurityProperties;
import com.hjk.init.hems.hemsinterface.config.integration.SecurityRegistry;
import com.hjk.init.hems.hemsinterface.exceptions.integration.SecurityFailure;
import java.util.ArrayList;
import java.util.Collections;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.HashSet;
import java.util.List;
import org.junit.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class IntegrationOutboundTest {
    @Test
    public void fourSwitchModesRemainIndependentForBothOutboundPartners() throws Exception {
        for (String partner : new String[]{"mainExam", "thirdParty"}) {
            for (int mode = 0; mode < 4; mode++) {
                SecurityTestSupport support = new SecurityTestSupport();
                IntegrationSecurityProperties.Direction direction = support.properties.getPartners().get(partner).getOutbound();
                direction.getToken().setEnabled((mode & 1) != 0);
                direction.getCrypto().setEnabled((mode & 2) != 0);
                support.registry = new SecurityRegistry(support.properties);
                SimulatedPartnerTransport transport = new SimulatedPartnerTransport(support);
                JsonNode response = transport.factory().bind(partner, partner + ".query", "/query", true, true, true)
                        .post(Collections.singletonMap("message", "中文"));
                assertThat(response.path("message").asText()).isEqualTo("中文");
                assertThat(transport.tokenCalls.size()).isEqualTo((mode & 1) != 0 ? 1 : 0);
                assertThat(transport.nonces.size()).isEqualTo((mode & 2) != 0 ? 1 : 0);
                assertThat(support.registry.policy(partner, true).isTokenEnabled()).isTrue();
            }
        }
    }

    @Test
    public void refreshesOnlyReadOperationsOnceAndGeneratesNewNonce() throws Exception {
        SecurityTestSupport support = new SecurityTestSupport();
        SimulatedPartnerTransport transport = new SimulatedPartnerTransport(support);
        transport.rejectFirst = true;
        transport.factory().bind("thirdParty", "thirdParty.query", "/query", true, true, true)
                .post(Collections.singletonMap("id", 1));
        assertThat(transport.businessCalls.get("thirdParty").get()).isEqualTo(2);
        assertThat(transport.tokenCalls.get("thirdParty").get()).isEqualTo(2);
        assertThat(new HashSet<>(transport.nonces)).hasSize(2);
        SimulatedPartnerTransport write = new SimulatedPartnerTransport(support);
        write.rejectFirst = true;
        assertThatThrownBy(() -> write.factory().bind("mainExam", "mainExam.write", "/write", true, true, false)
                .post(Collections.singletonMap("id", 2))).isInstanceOf(SecurityFailure.class);
        assertThat(write.businessCalls.get("mainExam").get()).isEqualTo(1);
    }

    @Test
    public void concurrentRequestsMergeRefreshAndIsolatePartners() throws Exception {
        SecurityTestSupport support = new SecurityTestSupport();
        SimulatedPartnerTransport transport = new SimulatedPartnerTransport(support);
        PartnerClientFactory factory = transport.factory();
        ExecutorService executor = Executors.newFixedThreadPool(8);
        try {
            List<Callable<JsonNode>> calls = new ArrayList<>();
            for (int index = 0; index < 24; index++) {
                String partner = index % 2 == 0 ? "mainExam" : "thirdParty";
                calls.add(() -> factory.bind(partner, partner + ".query", "/query", true, true, true)
                        .post(Collections.singletonMap("partner", partner)));
            }
            for (Future<JsonNode> result : executor.invokeAll(calls)) {
                assertThat(result.get().has("partner")).isTrue();
            }
            assertThat(transport.tokenCalls.get("mainExam").get()).isEqualTo(1);
            assertThat(transport.tokenCalls.get("thirdParty").get()).isEqualTo(1);
            assertThat(new HashSet<>(transport.nonces)).hasSize(24);
            assertThat(new HashSet<>(transport.authorizations)).containsExactlyInAnyOrder("Bearer mainExam-access-1", "Bearer thirdParty-access-1");
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    public void oneTokenServiceFailureDoesNotPoisonOtherTargetAndRejectsPlaintextSuccess() throws Exception {
        SecurityTestSupport support = new SecurityTestSupport();
        SimulatedPartnerTransport transport = new SimulatedPartnerTransport(support);
        transport.failToken = true;
        PartnerClientFactory factory = transport.factory();
        assertThatThrownBy(() -> factory.bind("thirdParty", "thirdParty.query", "/query", true, true, true).post(Collections.emptyMap()))
                .hasMessage("目标系统认证失败");
        assertThat(factory.bind("mainExam", "mainExam.query", "/query", true, true, true).post(Collections.emptyMap()).isObject()).isTrue();
        transport.plaintextResponse = true;
        assertThatThrownBy(() -> factory.bind("mainExam", "mainExam.query", "/query", true, true, true).post(Collections.emptyMap()))
                .hasMessage("目标系统调用失败或结果未知");
    }

    @Test
    public void authenticatedBusinessFailureResponsesAreDecrypted() throws Exception {
        SecurityTestSupport support = new SecurityTestSupport();
        SimulatedPartnerTransport transport = new SimulatedPartnerTransport(support);
        transport.businessStatus = 500;
        JsonNode response = transport.factory().bind("mainExam", "mainExam.query", "/query", true, true, true)
                .post(Collections.singletonMap("code", "BUSINESS_ERROR"));
        assertThat(response.path("code").asText()).isEqualTo("BUSINESS_ERROR");
    }
}
