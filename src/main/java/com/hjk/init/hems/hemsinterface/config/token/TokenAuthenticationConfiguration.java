package com.hjk.init.hems.hemsinterface.config.token;

import org.springframework.boot.context.properties.EnableConfigurationProperties;

import com.hjk.init.hems.hemsinterface.config.integration.IntegrationSecurityProperties;

import com.hjk.init.hems.hemsinterface.domain.token.RegisteredClient;
import com.hjk.init.hems.hemsinterface.service.token.IntegrationJwtCodec;
import com.hjk.init.hems.hemsinterface.service.token.IntegrationTokenService;

import java.time.Clock;
import java.util.Collections;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@EnableConfigurationProperties({TokenProperties.class, IntegrationSecurityProperties.class})
@Configuration
@ConditionalOnProperty(name = "api-token.enabled", havingValue = "true")
public class TokenAuthenticationConfiguration {
    @Bean
    public TokenRegistry tokenRegistry(TokenProperties properties) {
        return new TokenRegistry(properties);
    }

    @Bean("integrationClientAuthenticationManager")
    public AuthenticationManager integrationClientAuthenticationManager(TokenRegistry registry) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setPasswordEncoder(new BCryptPasswordEncoder());
        provider.setUserDetailsService(clientId -> {
            RegisteredClient client = registry.clients().get(clientId);
            if (client == null) {
                throw new UsernameNotFoundException("客户端凭证无效");
            }
            return User.withUsername(client.getClientId())
                    .password(client.getEncodedSecret())
                    .disabled(!client.isEnabled())
                    .authorities(client.getPermissions()
                            .toArray(new String[0])).build();
        });
        return new ProviderManager(Collections.singletonList(provider));
    }

    @Bean("integrationTokenJwtCodec")
    public IntegrationJwtCodec integrationTokenJwtCodec(TokenRegistry registry, IntegrationSecurityProperties crypto) {
        return new IntegrationJwtCodec(registry, crypto, Clock.systemUTC());
    }

    @Bean("integrationSecurityTokenService")
    public IntegrationTokenService integrationSecurityTokenService(
            @Qualifier("integrationClientAuthenticationManager") AuthenticationManager manager,
            IntegrationJwtCodec codec, TokenRegistry registry) {
        return new IntegrationTokenService(manager, codec, registry, Clock.systemUTC());
    }

}
