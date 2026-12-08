package com.hjk.init.hems.hemsinterface.model.integration;

import com.hjk.init.hems.hemsinterface.config.integration.IntegrationSecurityProperties;
import com.hjk.init.hems.hemsinterface.config.integration.SecurityRegistry;
import com.hjk.init.hems.hemsinterface.config.token.TokenProperties;
import org.junit.Test;
import static org.assertj.core.api.Assertions.assertThat;

public class RandomNoncePolicyTest {
    @Test
    public void randomNonceNeedsNoContextIncludingSharedKeys() {
        IntegrationSecurityProperties properties = new IntegrationSecurityProperties();
        properties.setEnvironment("test");
        IntegrationSecurityProperties.Partner partner = new IntegrationSecurityProperties.Partner();
        partner.getOutbound().setBaseUrl("http://localhost");
        for (IntegrationSecurityProperties.Direction direction : new IntegrationSecurityProperties.Direction[] {
                partner.getInbound(), partner.getOutbound() }) {
            direction.getCrypto().setKeyHex("0123456789abcdef0123456789abcdef");
            direction.getCrypto().setEnabled(true);
            direction.getCrypto().setRandomNonce(true);
        }
        properties.getPartners().put("mainExam", partner);
        SecurityRegistry registry = new SecurityRegistry(properties, new TokenProperties());
        assertThat(registry.policy("mainExam", true).isRandomNonce()).isTrue();
        assertThat(registry.policy("mainExam", true).getPeerInstanceIds()).isEmpty();
        assertThat(registry.policy("mainExam", true).getStateNamespace())
                .isEqualTo(registry.policy("mainExam", false).getStateNamespace());
    }
}
