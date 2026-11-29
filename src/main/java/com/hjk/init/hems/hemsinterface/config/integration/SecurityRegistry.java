package com.hjk.init.hems.hemsinterface.config.integration;

import com.hjk.init.hems.hemsinterface.util.integration.SecretValues;
import com.hjk.init.hems.hemsinterface.domain.bo.integration.DirectionPolicy;
import com.hjk.init.hems.hemsinterface.domain.bo.token.RegisteredClient;
import com.hjk.init.hems.hemsinterface.util.integration.SecurityChecks;
import com.hjk.init.hems.hemsinterface.util.integration.StrictJson;
import java.net.URI;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

public final class SecurityRegistry {
    private final IntegrationSecurityProperties properties;
    private final Map<String, DirectionPolicy> policies = new LinkedHashMap<>();
    private final Map<String, RegisteredClient> clients = new HashMap<>();
    private final PasswordEncoder passwords = new BCryptPasswordEncoder();

    public SecurityRegistry(IntegrationSecurityProperties source) {
        properties = StrictJson.copy(source, IntegrationSecurityProperties.class);
        boolean cryptoEnabled = properties.getPartners().values().stream().anyMatch(partner ->
                partner.getInbound().getCrypto().isEnabled() || partner.getOutbound().getCrypto().isEnabled());
        SecurityChecks.require(!cryptoEnabled || properties.getEnvironment() != null
                && properties.getEnvironment().length() <= 60
                && properties.getEnvironment().matches("[a-z0-9]+(?:-[a-z0-9]+)*"), "必须指定安全状态环境");
        properties.getPartners().forEach((name, partner) -> register(name, partner));
        if (properties.isEnabled()) {
            properties.getClients().forEach(this::registerClient);
        }
        validateSharedKeys();
    }

    private void register(String name, IntegrationSecurityProperties.Partner partner) {
        SecurityChecks.require(name.matches("[A-Za-z][A-Za-z0-9-]*"), "对接方标识无效");
        SecurityChecks.require(partner.getOperations().stream().allMatch(operation -> operation != null
                && operation.matches("[A-Za-z][A-Za-z0-9_.-]{0,199}")), "接口权限标识无效");
        DirectionPolicy inbound = new DirectionPolicy(name, true, partner.getInbound(), properties);
        DirectionPolicy outbound = new DirectionPolicy(name, false, partner.getOutbound(), properties);
        policies.put(name + ":inbound", inbound);
        policies.put(name + ":outbound", outbound);
        if (outbound.isTokenEnabled()) {
            validateHttpUrl(outbound.getSettings().getToken().getEndpointUrl());
            SecurityChecks.require(outbound.getSettings().getToken().getClientId() != null, "出站客户端账号未配置");
            SecretValues.require(outbound.getSettings().getToken().getClientSecret());
        }
        if (outbound.isCryptoEnabled() || outbound.isTokenEnabled()) {
            validateHttpUrl(outbound.getSettings().getBaseUrl());
        }
        SecurityChecks.require(outbound.getSettings().getConnectTimeoutMillis() > 0
                && outbound.getSettings().getReadTimeoutMillis() > 0, "出站超时无效");
        SecurityChecks.require(outbound.getSettings().getToken().getRefreshBeforeExpirySeconds() >= 0,
                "Token 提前刷新时间无效");
    }

    private void registerClient(IntegrationSecurityProperties.IssuedClient settings) {
        SecurityChecks.require(settings.getPermissions() != null && settings.getPermissions().stream().allMatch(
                permission -> permission != null && permission.matches("[A-Za-z][A-Za-z0-9_.:-]{0,199}")),
                "账号权限标识无效");
        SecurityChecks.require(settings.getClientId() != null && !settings.getClientId().trim().isEmpty(), "入站账号未配置");
        String secret = SecretValues.require(settings.getClientSecret());
        SecurityChecks.require(SecretValues.utf8(secret).length <= 72, "客户端凭证不能超过 72 个 UTF-8 字节");
        String encodedSecret = passwords.encode(secret);
        RegisteredClient client = new RegisteredClient(settings.getClientId(), settings.isEnabled(),
                encodedSecret, settings.getPermissions());
        SecurityChecks.require(clients.put(settings.getClientId(), client) == null, "入站 clientId 必须全局唯一");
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
                SecurityChecks.require(previous.getClockSkewMillis() == policy.getClockSkewMillis()
                        && previous.getReplayRetentionMillis() == policy.getReplayRetentionMillis(),
                        "相同实际密钥必须共用时间窗与重放保留策略");
                SecurityChecks.require(!previous.getPeerInstanceIds().contains(policy.getLocalInstanceId())
                        && !policy.getPeerInstanceIds().contains(previous.getLocalInstanceId()), "共享密钥实例范围冲突");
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

    public Map<String, RegisteredClient> clients() {
        return Collections.unmodifiableMap(clients);
    }

    public static URI validateHttpUrl(String value) {
        URI uri = URI.create(value == null ? "" : value);
        SecurityChecks.require(("http".equals(uri.getScheme()) || "https".equals(uri.getScheme()))
                && uri.getHost() != null && uri.getUserInfo() == null && uri.getFragment() == null, "HTTP 地址无效");
        return uri;
    }

}
