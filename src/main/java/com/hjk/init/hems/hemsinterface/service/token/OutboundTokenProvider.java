package com.hjk.init.hems.hemsinterface.service.token;

import com.hjk.init.hems.hemsinterface.client.integration.PartnerTransport;
import com.hjk.init.hems.hemsinterface.config.integration.IntegrationSecurityProperties;
import com.hjk.init.hems.hemsinterface.util.integration.SecretValues;
import com.hjk.init.hems.hemsinterface.domain.bo.integration.DirectionPolicy;
import com.hjk.init.hems.hemsinterface.domain.bo.token.AccessToken;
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
        Slot slot = cache.computeIfAbsent(identity(policy), ignored -> new Slot());
        synchronized (slot) {
            long now = clock.millis();
            if (slot.token == null || slot.refreshAt <= now) {
                OutboundTokenAdapter adapter = adapters.getOrDefault(policy.getPartner(), defaultAdapter);
                slot.token = adapter.fetch(policy, transport, now);
                long lead = Math.min(policy.getSettings().getToken().getRefreshBeforeExpirySeconds() * 1000L,
                        (slot.token.expiresAtMillis - now) / 2);
                slot.refreshAt = slot.token.expiresAtMillis - lead;
            }
            return slot.token;
        }
    }

    public void invalidate(DirectionPolicy policy, AccessToken rejected) {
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
        IntegrationSecurityProperties.Token settings = policy.getSettings().getToken();
        String credential = settings.getClientId() + "\n" + SecretValues.require(settings.getClientSecret());
        return policy.getPartner() + ":outbound:" + settings.getEndpointUrl() + ":"
                + SecretValues.fingerprint(SecretValues.utf8(credential));
    }

    private static final class Slot {
        private AccessToken token;
        private long refreshAt;
    }
}
