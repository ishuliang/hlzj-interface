package com.hjk.init.hems.hemsinterface.service.token;

import com.hjk.init.hems.hemsinterface.domain.dto.token.TokenRequest;
import com.hjk.init.hems.hemsinterface.config.integration.IntegrationSecurityProperties;
import com.hjk.init.hems.hemsinterface.util.integration.SecretValues;
import com.hjk.init.hems.hemsinterface.config.integration.SecurityRegistry;
import com.hjk.init.hems.hemsinterface.domain.bo.token.RegisteredClient;
import com.hjk.init.hems.hemsinterface.exceptions.integration.SecurityFailure;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;

@Slf4j
public final class IntegrationTokenService {
    private final AuthenticationManager manager;
    private final IntegrationJwtCodec codec;
    private final SecurityRegistry registry;
    private final IntegrationSecurityProperties.TokenService settings;
    private final Clock clock;

    public IntegrationTokenService(AuthenticationManager manager, IntegrationJwtCodec codec,
            SecurityRegistry registry, Clock clock) {
        this.manager = manager;
        this.codec = codec;
        this.registry = registry;
        this.settings = registry.snapshot().getTokenService();
        this.clock = clock;
    }

    public Map<String, Object> issue(TokenRequest request) {
        Authentication authenticated;
        if (SecretValues.utf8(request.getClientSecret()).length > 72) {
            log.warn("Token 认证失败 reason=密钥UTF-8字节长度超过72");
            throw SecurityFailure.unauthorized();
        }
        try {
            authenticated = manager.authenticate(new UsernamePasswordAuthenticationToken(
                    request.getClientId(), request.getClientSecret()));
        } catch (AuthenticationException failure) {
            log.warn("Token 认证失败 reason=客户端凭据无效 exceptionType={}", failure.getClass().getSimpleName());
            throw SecurityFailure.unauthorized();
        }
        RegisteredClient client = registry.clients().get(authenticated.getName());
        if (client == null || !client.isEnabled()) {
            log.warn("Token 认证失败 reason=客户端未注册或已禁用");
            throw SecurityFailure.unauthorized();
        }
        Instant issuedAt = Instant.ofEpochSecond(clock.instant().getEpochSecond());
        Instant expiresAt = issuedAt.plusSeconds(settings.getDefaultExpiresInSeconds());
        try {
            Map<String, Object> result = response(codec.issue(client, issuedAt, expiresAt), expiresAt);
            log.info("Token 签发成功 expiresAt={} expiresInSeconds={}", expiresAt, settings.getDefaultExpiresInSeconds());
            return result;
        } catch (IllegalStateException failure) {
            log.error("Token 签发失败 reason=签名服务不可用 exceptionType={}", failure.getClass().getSimpleName());
            throw SecurityFailure.unavailable();
        }
    }

    private Map<String, Object> response(String token, Instant expiry) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("code", "200");
        response.put("message", "成功");
        response.put("access_token", token);
        response.put("token_type", "Bearer");
        response.put("expires_in", settings.getDefaultExpiresInSeconds());
        response.put("expires_at", DateTimeFormatter.ISO_OFFSET_DATE_TIME
                .format(expiry.atZone(ZoneId.of("Asia/Shanghai"))));
        response.put("expires_at_local", DateTimeFormatter.ISO_OFFSET_DATE_TIME
                .format(expiry.atZone(ZoneId.of(settings.getExpiresAtLocalTimeZone()))));
        return response;
    }

}
