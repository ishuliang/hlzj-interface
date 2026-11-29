package com.hjk.init.hems.hemsinterface.service.token.adapter;

import com.fasterxml.jackson.databind.JsonNode;
import com.hjk.init.hems.hemsinterface.client.integration.PartnerTransport;
import com.hjk.init.hems.hemsinterface.config.integration.IntegrationSecurityProperties;
import com.hjk.init.hems.hemsinterface.util.integration.SecretValues;
import com.hjk.init.hems.hemsinterface.config.integration.SecurityRegistry;
import com.hjk.init.hems.hemsinterface.domain.bo.integration.DirectionPolicy;
import com.hjk.init.hems.hemsinterface.domain.bo.token.AccessToken;
import com.hjk.init.hems.hemsinterface.exceptions.integration.SecurityFailure;
import com.hjk.init.hems.hemsinterface.util.integration.SecurityChecks;
import com.hjk.init.hems.hemsinterface.util.integration.StrictJson;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ClientCredentialsTokenAdapter implements OutboundTokenAdapter {
    @Override
    public AccessToken fetch(DirectionPolicy policy, PartnerTransport rawTransport, long nowMillis) {
        IntegrationSecurityProperties.Token settings = policy.getSettings().getToken();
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
