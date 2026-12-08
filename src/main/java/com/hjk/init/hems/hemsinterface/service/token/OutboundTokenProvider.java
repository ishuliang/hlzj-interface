package com.hjk.init.hems.hemsinterface.service.token;

import com.hjk.init.hems.hemsinterface.config.token.TokenProperties;

import com.hjk.init.hems.hemsinterface.client.integration.PartnerTransport;
import com.hjk.init.hems.hemsinterface.util.integration.SecretValues;
import com.hjk.init.hems.hemsinterface.domain.integration.DirectionPolicy;
import com.hjk.init.hems.hemsinterface.domain.token.AccessToken;
import com.hjk.init.hems.hemsinterface.exceptions.SecurityFailure;
import com.hjk.init.hems.hemsinterface.service.token.adapter.ClientCredentialsTokenAdapter;
import com.hjk.init.hems.hemsinterface.service.token.adapter.OutboundTokenAdapter;
import java.time.Clock;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

public final class OutboundTokenProvider {
    private final Map<String, Slot> cache = new ConcurrentHashMap<>();
    private final Map<String, OutboundTokenAdapter> adapters;
    private final OutboundTokenAdapter defaultAdapter = new ClientCredentialsTokenAdapter();
    private final PartnerTransport transport;
    private final Clock clock;

    public OutboundTokenProvider(PartnerTransport transport, Clock clock,
                                 Map<String, OutboundTokenAdapter> adapters) {
        this.transport = transport;
        this.clock = clock;
        this.adapters = new java.util.HashMap<>(adapters);
    }

    public AccessToken get(DirectionPolicy policy) {
        return get(policy, transport);
    }

    /** 使用调用方的 HTTP 传输配置，缓存仍按对接方、地址和凭据共享。 */
    public AccessToken get(DirectionPolicy policy, PartnerTransport tokenTransport) {
        String fixedToken = policy.getTokenSettings().getFixedToken();
        if (org.springframework.util.StringUtils.hasText(fixedToken)) {
            return new AccessToken(fixedToken, "Bearer", AccessToken.NEVER_EXPIRES_AT_MILLIS);
        }
        Slot slot = cache.computeIfAbsent(identity(policy), ignored -> new Slot());
        synchronized (slot) {
            long now = clock.millis();
            if (slot.token == null || slot.refreshAt <= now) {
                OutboundTokenAdapter adapter = adapters.getOrDefault(policy.getPartner(), defaultAdapter);
                AccessToken fetched = adapter.fetch(policy, tokenTransport, now);
                long receivedAt = clock.millis();
                if (fetched.expiresAtMillis <= receivedAt) {
                    throw new SecurityFailure(502, "DOWNSTREAM_AUTH_ERROR", "目标系统 Token 已过期");
                }
                slot.token = fetched;
                long lead = Math.min(policy.getTokenSettings().getRefreshBeforeExpirySeconds() * 1000L,
                        slot.token.expiresAtMillis - receivedAt);
                slot.refreshAt = slot.token.expiresAtMillis == AccessToken.NEVER_EXPIRES_AT_MILLIS
                        ? AccessToken.NEVER_EXPIRES_AT_MILLIS : slot.token.expiresAtMillis - lead;
            }
            return slot.token;
        }
    }

    public void invalidate(DirectionPolicy policy, AccessToken rejected) {
        if (org.springframework.util.StringUtils.hasText(policy.getTokenSettings().getFixedToken())) {
            return;
        }
        Slot slot = cache.get(identity(policy));
        if (slot != null) {
            synchronized (slot) {
                if (slot.token == rejected) {
                    slot.token = null;
                }
            }
        }
    }

    private String identity(DirectionPolicy policy) {
        TokenProperties.Token settings = policy.getTokenSettings();
        String credential = settings.getClientId() + "\n" + SecretValues.require(settings.getClientSecret());
        return policy.getPartner() + ":outbound:" + settings.getEndpointUrl() + ":"
                + SecretValues.fingerprint(SecretValues.utf8(credential));
    }

    private static final class Slot {
        private AccessToken token;
        private long refreshAt;
    }
}
