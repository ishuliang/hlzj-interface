package com.hjk.init.hems.hemsinterface.service.token;

import com.hjk.init.hems.hemsinterface.config.integration.SecurityRegistry;
import com.hjk.init.hems.hemsinterface.domain.bo.token.RegisteredClient;
import java.util.stream.Collectors;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

public final class RegisteredClientJwtConverter implements Converter<Jwt, AbstractAuthenticationToken> {
    private final SecurityRegistry registry;

    public RegisteredClientJwtConverter(SecurityRegistry registry) {
        this.registry = registry;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        RegisteredClient client = registry.clients().get(jwt.getSubject());
        if (client == null || !client.isEnabled()) {
            throw new OAuth2AuthenticationException(new OAuth2Error("invalid_token"));
        }
        return new JwtAuthenticationToken(jwt, client.getPermissions().stream()
                .map(SimpleGrantedAuthority::new).collect(Collectors.toList()));
    }
}
