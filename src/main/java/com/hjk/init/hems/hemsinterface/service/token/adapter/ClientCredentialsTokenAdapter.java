package com.hjk.init.hems.hemsinterface.service.token.adapter;

import com.hjk.init.hems.hemsinterface.config.token.TokenProperties;

import com.fasterxml.jackson.databind.JsonNode;
import com.hjk.init.hems.hemsinterface.client.integration.PartnerTransport;
import com.hjk.init.hems.hemsinterface.util.integration.SecretValues;
import com.hjk.init.hems.hemsinterface.config.integration.SecurityRegistry;
import com.hjk.init.hems.hemsinterface.domain.integration.DirectionPolicy;
import com.hjk.init.hems.hemsinterface.domain.token.AccessToken;
import com.hjk.init.hems.hemsinterface.exceptions.SecurityFailure;
import com.hjk.init.hems.hemsinterface.util.integration.SecurityChecks;
import com.hjk.init.hems.hemsinterface.util.integration.StrictJson;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ClientCredentialsTokenAdapter implements OutboundTokenAdapter {
    @Override
    public AccessToken fetch(DirectionPolicy policy, PartnerTransport rawTransport, long nowMillis) {
        TokenProperties.Token settings = policy.getTokenSettings();
        Map<String, String> request = new LinkedHashMap<>();
        request.put("grant_type", "client_credentials");
        request.put("client_id", settings.getClientId());
        request.put("client_secret", SecretValues.require(settings.getClientSecret()));
        PartnerTransport.Reply response = rawTransport.post(SecurityRegistry.validateHttpUrl(settings.getEndpointUrl()),
                Collections.emptyMap(), StrictJson.write(request), 16384, policy);
        if (response.status != 200) {
            throw new SecurityFailure(502, "DOWNSTREAM_AUTH_ERROR", "目标系统认证失败");
        }
        try {
            JsonNode root = StrictJson.read(response.body);
            if (root.path("never_expire").isBoolean() && root.path("never_expire").booleanValue()) {
                SecurityChecks.require(root.path("expires_in").isIntegralNumber()
                        && root.path("expires_in").longValue() == -1 && !root.hasNonNull("expires_at"),
                        "目标永久 Token 响应无效");
                return new AccessToken(root.path("access_token").textValue(), root.path("token_type").textValue(),
                        AccessToken.NEVER_EXPIRES_AT_MILLIS);
            }
            SecurityChecks.require(root.path("expires_in").isIntegralNumber(), "目标 Token 有效期无效");
            long lifetime = root.path("expires_in").longValue();
            SecurityChecks.require(lifetime > 0 && lifetime <= 86400, "目标 Token 有效期无效");
            long expiresAt = nowMillis + lifetime * 1000L;
            if (root.has("expires_at")) {
                expiresAt = Math.min(expiresAt, Instant.parse(root.get("expires_at").textValue()).toEpochMilli());
            }
            SecurityChecks.require(expiresAt > nowMillis, "目标 Token 已过期");
            return new AccessToken(root.path("access_token").textValue(), root.path("token_type").textValue(), expiresAt);
        } catch (RuntimeException failure) {
            throw new SecurityFailure(502, "DOWNSTREAM_AUTH_ERROR", "目标系统认证响应无效");
        }
    }
}
