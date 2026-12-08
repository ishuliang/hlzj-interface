package com.hjk.init.hems.hemsinterface.config.integration;

import com.hjk.init.hems.hemsinterface.domain.token.AccessToken;
import com.hjk.init.hems.hemsinterface.util.integration.SecretValues;
import com.hjk.init.hems.hemsinterface.domain.integration.DirectionPolicy;
import com.hjk.init.hems.hemsinterface.config.token.TokenProperties;
import com.hjk.init.hems.hemsinterface.util.integration.SecurityChecks;
import com.hjk.init.hems.hemsinterface.util.integration.StrictJson;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

public final class SecurityRegistry {
    private final IntegrationSecurityProperties properties;
    private final TokenProperties tokens;
    private final Map<String, DirectionPolicy> policies = new LinkedHashMap<>();

    public SecurityRegistry(IntegrationSecurityProperties source, TokenProperties tokens) {
        this.tokens = StrictJson.copy(tokens, TokenProperties.class);
        properties = StrictJson.copy(source, IntegrationSecurityProperties.class);
        boolean cryptoEnabled = properties.getPartners().values().stream().anyMatch(partner ->
                partner.getInbound().getCrypto().isEnabled() || partner.getOutbound().getCrypto().isEnabled());
        SecurityChecks.require(!cryptoEnabled || properties.getEnvironment() != null
                && properties.getEnvironment().length() <= 60
                && properties.getEnvironment().matches("[a-z0-9]+(?:-[a-z0-9]+)*"), "必须指定安全状态环境");
        properties.getPartners().forEach((name, partner) -> register(name, partner));
        validateSharedKeys();
    }

    private void register(String name, IntegrationSecurityProperties.Partner partner) {
        SecurityChecks.require(name.matches("[A-Za-z][A-Za-z0-9-]*"), "对接方标识无效");
        SecurityChecks.require(partner.getOperations().stream().allMatch(operation -> operation != null
                && operation.matches("[A-Za-z][A-Za-z0-9_.-]{0,199}")), "接口权限标识无效");
        DirectionPolicy inbound = new DirectionPolicy(name, true, partner.getInbound(), properties, new TokenProperties.Token());
        DirectionPolicy outbound = new DirectionPolicy(name, false, partner.getOutbound(), properties,
                tokens.getOutbound().getOrDefault(name, new TokenProperties.Token()));
        policies.put(name + ":inbound", inbound);
        policies.put(name + ":outbound", outbound);
        if (outbound.isTokenEnabled()) {
            if (org.springframework.util.StringUtils.hasText(outbound.getTokenSettings().getFixedToken())) {
                new AccessToken(outbound.getTokenSettings().getFixedToken(),
                        "Bearer", AccessToken.NEVER_EXPIRES_AT_MILLIS);
            } else {
                validateHttpUrl(outbound.getTokenSettings().getEndpointUrl());
                SecurityChecks.require(outbound.getTokenSettings().getClientId() != null, "出站客户端账号未配置");
                SecretValues.require(outbound.getTokenSettings().getClientSecret());
            }
        }
        if (outbound.isCryptoEnabled() || outbound.isTokenEnabled()) {
            validateHttpUrl(outbound.getSettings().getBaseUrl());
        }
        SecurityChecks.require(outbound.getSettings().getConnectTimeoutMillis() > 0
                && outbound.getSettings().getReadTimeoutMillis() > 0, "出站超时无效");
        SecurityChecks.require(outbound.getTokenSettings().getRefreshBeforeExpirySeconds() >= 0,
                "Token 提前刷新时间无效");
    }

    private void validateSharedKeys() {
        for (DirectionPolicy policy : policies.values()) {
            if (!policy.isCryptoEnabled()) {
                continue;
            }
            for (DirectionPolicy previous : policies.values()) {
                if (previous == policy || !policy.getKeyNamespace().equals(previous.getKeyNamespace())) {
                    continue;
                }
                SecurityChecks.require(previous.getStateNamespace().equals(policy.getStateNamespace()),
                        "相同实际密钥必须共用持久化命名空间");
                SecurityChecks.require(previous.isRandomNonce() == policy.isRandomNonce(),
                        "相同实际密钥必须使用相同 nonce 策略");
                SecurityChecks.require(previous.getClockSkewMillis() == policy.getClockSkewMillis()
                        && previous.getReplayRetentionMillis() == policy.getReplayRetentionMillis(),
                        "相同实际密钥必须共用时间窗与重放保留策略");
                if (!policy.isRandomNonce()) {
                    SecurityChecks.require(!previous.getPeerInstanceIds().contains(policy.getLocalInstanceId())
                            && !policy.getPeerInstanceIds().contains(previous.getLocalInstanceId()), "共享密钥实例范围冲突");
                }
            }
        }
    }

    public DirectionPolicy policy(String partner, boolean inbound) {
        DirectionPolicy policy = policies.get(partner + (inbound ? ":inbound" : ":outbound"));
        SecurityChecks.require(policy != null, "对接方未登记");
        return policy;
    }

    public void operation(String partner, String operation) {
        IntegrationSecurityProperties.Partner settings = properties.getPartners().get(partner);
        SecurityChecks.require(operation != null && settings != null && settings.getOperations().contains(operation), "接口权限标识未登记");
    }

    public IntegrationSecurityProperties snapshot() {
        return StrictJson.copy(properties, IntegrationSecurityProperties.class);
    }

    public static URI validateHttpUrl(String value) {
        URI uri = URI.create(value == null ? "" : value);
        SecurityChecks.require(("http".equals(uri.getScheme()) || "https".equals(uri.getScheme()))
                && uri.getHost() != null && uri.getUserInfo() == null && uri.getFragment() == null, "HTTP 地址无效");
        return uri;
    }

}
