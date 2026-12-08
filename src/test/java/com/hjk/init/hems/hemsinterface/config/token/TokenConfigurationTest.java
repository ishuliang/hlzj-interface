package com.hjk.init.hems.hemsinterface.config.token;

import com.hjk.init.hems.hemsinterface.config.integration.SecurityRegistry;
import com.hjk.init.hems.hemsinterface.config.token.TokenAuthenticationConfiguration;
import com.hjk.init.hems.hemsinterface.config.token.TokenRegistry;
import com.hjk.init.hems.hemsinterface.service.token.IntegrationJwtCodec;
import com.hjk.init.hems.hemsinterface.service.token.RegisteredClientJwtConverter;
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
    public void fixedTestTokenUsesAccountPermissions() {
        String token = "test-token-012345678901234567890123456789";
        runner.withPropertyValues("api-token.test-tokens-enabled=true",
                "api-token.clients[0].test-token=" + token,
                "api-token.clients[0].permissions[0]=hl").run(context -> {
            IntegrationJwtCodec codec = context.getBean(IntegrationJwtCodec.class);
            org.springframework.security.oauth2.jwt.Jwt jwt = codec.decode(token);
            assertThat(jwt.getExpiresAt()).isNull();
            assertThat(new RegisteredClientJwtConverter(
                    context.getBean(TokenRegistry.class)).convert(jwt).getAuthorities())
                    .extracting("authority").containsExactly("hl");
        });
    }

    @Test
    public void fixedTestTokenIsRejectedByDefault() {
        String token = "test-token-012345678901234567890123456789";
        runner.withPropertyValues("api-token.clients[0].test-token=" + token).run(context -> {
            org.assertj.core.api.Assertions.assertThatThrownBy(() ->
                    context.getBean(IntegrationJwtCodec.class).decode(token))
                    .isInstanceOf(org.springframework.security.oauth2.jwt.JwtException.class);
        });
    }

    @Test
    public void outboundFixedTokenDoesNotRequireClientSecret() {
        runner.withPropertyValues("api-token.outbound.thirdParty.enabled=true",
                "api-token.outbound.thirdParty.fixed-token=fixed-token")
                .run(context -> assertThat(context).hasNotFailed().hasSingleBean(IntegrationJwtCodec.class));
    }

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
