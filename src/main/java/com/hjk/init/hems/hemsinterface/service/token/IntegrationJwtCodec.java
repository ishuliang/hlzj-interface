package com.hjk.init.hems.hemsinterface.service.token;

import com.hjk.init.hems.hemsinterface.config.token.TokenProperties;
import com.hjk.init.hems.hemsinterface.config.integration.IntegrationSecurityProperties;
import com.hjk.init.hems.hemsinterface.util.integration.SecretValues;
import com.hjk.init.hems.hemsinterface.config.token.TokenRegistry;
import com.hjk.init.hems.hemsinterface.domain.token.RegisteredClient;
import com.hjk.init.hems.hemsinterface.util.integration.SecurityChecks;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.text.ParseException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;

public final class IntegrationJwtCodec implements JwtDecoder {
    private final TokenProperties.TokenService settings;
    private final byte[] signingKey;
    private final Clock clock;
    private final TokenRegistry registry;
    private final JwtTimestampValidator timestamps;

    public IntegrationJwtCodec(TokenRegistry registry, IntegrationSecurityProperties crypto, Clock clock) {
        settings = registry.snapshot().getTokenService();
        this.clock = clock;
        this.registry = registry;
        SecurityChecks.require(registry.clients().values().stream().anyMatch(RegisteredClient::isEnabled),
                "全局鉴权开启时必须登记至少一个启用的客户端");
        String signingSecret = SecretValues.require(settings.getSigningKey());
        signingKey = SecretValues.utf8(signingSecret);
        SecurityChecks.require(signingKey.length >= 32, "Token 签名密钥至少需要 32 字节");
        SecurityChecks.require(settings.isNeverExpire() || settings.getDefaultExpiresInSeconds() > 0
                && settings.getDefaultExpiresInSeconds() <= 86400, "Token 有效期必须在 1~86400 秒");
        SecurityChecks.require(settings.getIssuer() != null && !settings.getIssuer().isEmpty()
                && settings.getAudience() != null && !settings.getAudience().isEmpty(), "Token 签发域未配置");
        ZoneId.of(settings.getExpiresAtLocalTimeZone());
        validateSecretSeparation(registry, crypto, signingSecret);
        timestamps = new JwtTimestampValidator(Duration.ZERO);
        timestamps.setClock(clock);
    }

    private void validateSecretSeparation(TokenRegistry registry, IntegrationSecurityProperties crypto, String signingSecret) {
        for (TokenProperties.IssuedClient client : registry.snapshot().getClients()) {
            validateClientSecret(SecretValues.require(client.getClientSecret()), signingSecret, null);
        }
        for (TokenProperties.Token outbound : registry.snapshot().getOutbound().values()) {
            if (outbound.isEnabled() && !org.springframework.util.StringUtils.hasText(outbound.getFixedToken())) {
                validateClientSecret(SecretValues.require(outbound.getClientSecret()), signingSecret, null);
            }
        }
        if (!crypto.isEnabled()) {
            return;
        }
        for (String partnerName : crypto.getPartners().keySet()) {
            IntegrationSecurityProperties.Partner partner = crypto.getPartners().get(partnerName);
            for (IntegrationSecurityProperties.Direction direction : new IntegrationSecurityProperties.Direction[]{
                    partner.getInbound(), partner.getOutbound()}) {
                String cryptoSecret = direction.getCrypto().isEnabled()
                        ? SecretValues.require(direction.getCrypto().getKeyHex()) : null;
                SecurityChecks.require(!signingSecret.equals(cryptoSecret), "Token 签名密钥不能复用 SM4 密钥");
                for (TokenProperties.IssuedClient client : registry.snapshot().getClients()) {
                    validateClientSecret(SecretValues.require(client.getClientSecret()), signingSecret, cryptoSecret);
                }
                TokenProperties.Token outbound = registry.snapshot().getOutbound().getOrDefault(partnerName, new TokenProperties.Token());
                if (direction == partner.getOutbound() && outbound.isEnabled()
                        && !org.springframework.util.StringUtils.hasText(outbound.getFixedToken())) {
                    validateClientSecret(SecretValues.require(registry.snapshot().getOutbound().get(partnerName).getClientSecret()), signingSecret, cryptoSecret);
                }
            }
        }
    }

    private void validateClientSecret(String secret, String signingSecret, String cryptoSecret) {
        SecurityChecks.require(!secret.equals(signingSecret) && !secret.equals(cryptoSecret),
                "客户端凭证不能复用 Token 签名密钥或 SM4 密钥");
    }

    public String issue(RegisteredClient client, Instant issuedAt, Instant expiresAt) {
        SecurityChecks.require(expiresAt != null || settings.isNeverExpire(), "未开启永久 Token 模式");
        JWTClaimsSet.Builder builder = new JWTClaimsSet.Builder().issuer(settings.getIssuer()).audience(settings.getAudience())
                .subject(client.getClientId())
                .issueTime(Date.from(issuedAt)).jwtID(UUID.randomUUID().toString());
        if (expiresAt == null) {
            builder.claim("never_expire", true);
        } else {
            builder.expirationTime(Date.from(expiresAt));
        }
        JWTClaimsSet claims = builder.build();
        SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.HS256).type(JOSEObjectType.JWT).build(), claims);
        try {
            jwt.sign(new MACSigner(signingKey));
            return jwt.serialize();
        } catch (JOSEException failure) {
            throw new IllegalStateException("Token 签发失败", failure);
        }
    }

    @Override
    public Jwt decode(String token) throws JwtException {
        String testClient = registry.testTokenClient(token);
        if (testClient != null) {
            // 后续仍由 RegisteredClientJwtConverter 校验账户状态并加载权限。
            return new Jwt(token, null, null,
                    java.util.Collections.singletonMap("alg", "test-token"),
                    java.util.Collections.singletonMap("sub", testClient));
        }
        try {
            SignedJWT signed = SignedJWT.parse(token);
            if (!JWSAlgorithm.HS256.equals(signed.getHeader().getAlgorithm()) || !signed.verify(new MACVerifier(signingKey))) {
                throw new JwtException("访问令牌无效或已过期");
            }
            JWTClaimsSet parsed = signed.getJWTClaimsSet();
            Instant issuedAt = parsed.getIssueTime() == null ? null : parsed.getIssueTime().toInstant();
            Instant expiresAt = parsed.getExpirationTime() == null ? null : parsed.getExpirationTime().toInstant();
            Map<String, Object> claims = new LinkedHashMap<>(parsed.getClaims());
            claims.put("iat", issuedAt);
            if (expiresAt != null) {
                claims.put("exp", expiresAt);
            } else {
                claims.remove("exp");
            }
            if (parsed.getNotBeforeTime() != null) {
                claims.put("nbf", parsed.getNotBeforeTime().toInstant());
            }
            claims.put("aud", parsed.getAudience());
            Jwt jwt = new Jwt(token, issuedAt, expiresAt, signed.getHeader().toJSONObject(), claims);
            validate(jwt);
            return jwt;
        } catch (ParseException | JOSEException | IllegalArgumentException failure) {
            throw new JwtException("访问令牌无效或已过期");
        }
    }

    private void validate(Jwt jwt) {
        boolean permanent = settings.isNeverExpire() && Boolean.TRUE.equals(jwt.getClaims().get("never_expire"))
                && jwt.getExpiresAt() == null;
        OAuth2TokenValidatorResult timeResult = timestamps.validate(jwt);
        if (timeResult.hasErrors() || jwt.getIssuedAt() == null || jwt.getIssuedAt().isAfter(clock.instant())
                || !permanent && (jwt.getExpiresAt() == null || !jwt.getExpiresAt().isAfter(clock.instant())
                        || !jwt.getExpiresAt().isAfter(jwt.getIssuedAt()))
                || !settings.getIssuer().equals(jwt.getClaimAsString("iss"))
                || jwt.getAudience() == null || !jwt.getAudience().contains(settings.getAudience())) {
            throw new JwtException("访问令牌无效或已过期");
        }
    }
}
