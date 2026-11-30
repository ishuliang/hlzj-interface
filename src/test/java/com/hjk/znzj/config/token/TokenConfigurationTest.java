package com.hjk.znzj.config.token;

import com.hjk.znzj.config.integration.SecurityRegistry;
import com.hjk.znzj.service.token.IntegrationJwtCodec;
import org.junit.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import static org.assertj.core.api.Assertions.assertThat;

public class TokenConfigurationTest {
    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(TokenAuthenticationConfiguration.class)
            .withPropertyValues("api-token.enabled=true",
                    "api-token.token-service.signing-key=01234567890123456789012345678901",
                    "api-token.clients[0].client-id=test",
                    "api-token.clients[0].client-secret=test-secret");

    @Test
    public void tokenWorksWithoutCryptoRegistry() {
        runner.run(context -> {
            assertThat(context).hasNotFailed().hasSingleBean(TokenRegistry.class)
                    .hasSingleBean(IntegrationJwtCodec.class).doesNotHaveBean(SecurityRegistry.class);
            AuthenticationManager manager = context.getBean(AuthenticationManager.class);
            assertThat(manager.authenticate(
                    new UsernamePasswordAuthenticationToken("test", "test-secret")).isAuthenticated()).isTrue();
        });
    }

    @Test
    public void cryptoSwitchDoesNotEnableToken() {
        runner.withPropertyValues("api-token.enabled=false", "api-security.enabled=true")
                .run(context -> assertThat(context).hasNotFailed()
                        .doesNotHaveBean(TokenRegistry.class).doesNotHaveBean(IntegrationJwtCodec.class));
    }
}
