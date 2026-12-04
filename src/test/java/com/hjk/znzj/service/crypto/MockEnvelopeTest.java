package com.hjk.znzj.service.crypto;

import com.hjk.znzj.config.integration.IntegrationSecurityProperties;
import com.hjk.znzj.config.integration.SecurityRegistry;
import com.hjk.znzj.config.token.TokenProperties;
import com.hjk.znzj.exception.SecurityFailure;
import com.hjk.znzj.model.integration.DirectionPolicy;
import com.hjk.znzj.repository.crypto.SecurityStateStore;
import com.hjk.znzj.util.crypto.Sm4GcmCipher;
import com.hjk.znzj.util.integration.SecretValues;
import com.hjk.znzj.util.integration.StrictJson;
import com.hjk.znzj.service.kangping.impl.MockCryptoServiceImpl;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.ObjectProvider;
import java.time.Clock;
import org.junit.Test;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

public class MockEnvelopeTest {
    @Test
    public void requestAndResponseUseTheirOwnDirectionAndDebugDoesNotConsumeReplayState() {
        IntegrationSecurityProperties properties = new IntegrationSecurityProperties();
        properties.setEnvironment("test");
        IntegrationSecurityProperties.Partner partner = new IntegrationSecurityProperties.Partner();
        partner.getOutbound().setBaseUrl("http://localhost");
        for (IntegrationSecurityProperties.Direction direction : new IntegrationSecurityProperties.Direction[] {
                partner.getInbound(), partner.getOutbound() }) {
            direction.getCrypto().setEnabled(true);
            direction.getCrypto().setRandomNonce(true);
            direction.getCrypto().setKeyHex("0123456789abcdef0123456789abcdef");
        }
        properties.getPartners().put("mainExam", partner);
        partner.getOutbound().getCrypto().setKeyHex("abcdef0123456789abcdef0123456789");
        SecurityRegistry registry = new SecurityRegistry(properties, new TokenProperties());
        DirectionPolicy inbound = registry.policy("mainExam", true);
        DirectionPolicy outbound = registry.policy("mainExam", false);
        SecurityStateStore state = mock(SecurityStateStore.class);
        when(state.acceptNonce(any(), any(), anyLong())).thenReturn(true);
        EnvelopeService service = new EnvelopeService(new Sm4GcmCipher(), state, Clock.systemUTC());
        byte[] body = SecretValues.utf8("{\"state\":3}");
        ObjectProvider<SecurityRegistry> registries = mock(ObjectProvider.class);
        ObjectProvider<EnvelopeService> envelopes = mock(ObjectProvider.class);
        when(registries.getIfAvailable()).thenReturn(registry);
        when(envelopes.getIfAvailable()).thenReturn(service);
        MockCryptoServiceImpl mockService = new MockCryptoServiceImpl(registries, envelopes);
        JsonNode json = StrictJson.read(body);
        for (String direction : new String[] {"request", "response"}) {
            assertThat(StrictJson.read(service.decryptMock("request".equals(direction) ? inbound : outbound,
                    StrictJson.write(mockService.encrypt("mainExam", direction, json))))).isEqualTo(json);
        }
        assertThatThrownBy(() -> mockService.encrypt("mainExam", "invalid", json))
                .isInstanceOf(SecurityFailure.class).hasMessageContaining("direction");
        byte[] request = service.encryptMockRequest(inbound, body);
        assertThat(service.decryptMock(inbound, request)).isEqualTo(body);
        assertThat(service.decryptMock(inbound, request)).isEqualTo(body);
        verify(state, never()).acceptNonce(any(), any(), anyLong());
        assertThat(service.decrypt(inbound, request)).isEqualTo(body);
        verify(state).acceptNonce(any(), any(), anyLong());
        byte[] response = service.encryptMockResponse(outbound, body);
        assertThat(service.decryptMock(outbound, response)).isEqualTo(body);
        assertThatThrownBy(() -> service.decryptMock(inbound, response)).isInstanceOf(SecurityFailure.class);
        assertThatThrownBy(() -> service.decryptMock(outbound, request)).isInstanceOf(SecurityFailure.class);
        assertThatThrownBy(() -> service.encryptMockRequest(outbound, body)).isInstanceOf(SecurityFailure.class);
    }
}
