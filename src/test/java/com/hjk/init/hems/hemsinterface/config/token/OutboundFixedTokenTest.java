package com.hjk.init.hems.hemsinterface.config.token;

import com.hjk.init.hems.hemsinterface.config.integration.IntegrationSecurityProperties;
import com.hjk.init.hems.hemsinterface.config.integration.SecurityRegistry;
import com.hjk.init.hems.hemsinterface.config.token.TokenProperties;
import com.hjk.init.hems.hemsinterface.domain.integration.DirectionPolicy;
import com.hjk.init.hems.hemsinterface.domain.token.AccessToken;
import com.hjk.init.hems.hemsinterface.service.token.OutboundTokenProvider;
import java.time.Clock;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Test;
import static org.assertj.core.api.Assertions.assertThat;

public class OutboundFixedTokenTest {
    private DirectionPolicy policy(String fixedToken) {
        TokenProperties.Token settings = new TokenProperties.Token();
        settings.setEnabled(true);
        settings.setFixedToken(fixedToken);
        if (fixedToken == null || fixedToken.trim().isEmpty()) {
            settings.setEndpointUrl("https://example.com/api/auth/token");
            settings.setClientId("client");
            settings.setClientSecret("secret");
        }
        TokenProperties tokens = new TokenProperties();
        tokens.getOutbound().put("thirdParty", settings);
        IntegrationSecurityProperties properties = new IntegrationSecurityProperties();
        IntegrationSecurityProperties.Partner partner = new IntegrationSecurityProperties.Partner();
        partner.getOutbound().setBaseUrl("https://example.com");
        properties.getPartners().put("thirdParty", partner);
        return new SecurityRegistry(properties, tokens).policy("thirdParty", false);
    }

    @Test
    public void fixedTokenNeedsNoCredentialsAndNeverCallsEndpointEvenAfterInvalidation() {
        DirectionPolicy policy = policy("fixed-token");
        OutboundTokenProvider provider = new OutboundTokenProvider((uri, headers, body, max, p) -> {
            throw new AssertionError("Fixed token must not call endpoint");
        }, Clock.systemUTC(), Collections.emptyMap());
        AccessToken token = provider.get(policy);
        assertThat(token.value).isEqualTo("fixed-token");
        assertThat(token.type).isEqualTo("Bearer");
        assertThat(token.expiresAtMillis).isEqualTo(AccessToken.NEVER_EXPIRES_AT_MILLIS);
        provider.invalidate(policy, token);
        assertThat(provider.get(policy).value).isEqualTo("fixed-token");
    }

    @Test
    public void blankFixedTokenUsesDynamicAdapterAndCache() {
        AtomicInteger requests = new AtomicInteger();
        OutboundTokenProvider provider = new OutboundTokenProvider(null, Clock.systemUTC(),
                Collections.singletonMap("thirdParty", (p, transport, now) -> {
                    requests.incrementAndGet();
                    return new AccessToken("dynamic-token", "Bearer", now + 120000);
                }));
        DirectionPolicy policy = policy(" ");
        AccessToken first = provider.get(policy);
        assertThat(provider.get(policy)).isSameAs(first);
        assertThat(requests.get()).isEqualTo(1);
        provider.invalidate(policy, first);
        assertThat(provider.get(policy)).isNotSameAs(first);
        assertThat(requests.get()).isEqualTo(2);
    }
}
