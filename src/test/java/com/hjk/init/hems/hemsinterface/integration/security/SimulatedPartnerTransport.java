package com.hjk.init.hems.hemsinterface.integration.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.hjk.init.hems.hemsinterface.client.integration.PartnerClientFactory;
import com.hjk.init.hems.hemsinterface.client.integration.PartnerTransport;
import com.hjk.init.hems.hemsinterface.util.integration.SecretValues;
import com.hjk.init.hems.hemsinterface.domain.bo.integration.DirectionPolicy;
import com.hjk.init.hems.hemsinterface.service.token.OutboundTokenProvider;
import com.hjk.init.hems.hemsinterface.util.integration.StrictJson;
import java.net.URI;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.List;
import java.util.Map;

final class SimulatedPartnerTransport implements PartnerTransport {
    final SecurityTestSupport support;
    final Map<String, AtomicInteger> tokenCalls = new ConcurrentHashMap<>();
    final Map<String, AtomicInteger> businessCalls = new ConcurrentHashMap<>();
    final List<String> nonces = new CopyOnWriteArrayList<>();
    final List<String> authorizations = new CopyOnWriteArrayList<>();
    volatile boolean rejectFirst;
    volatile boolean failToken;
    volatile boolean plaintextResponse;
    volatile int businessStatus = 200;

    SimulatedPartnerTransport(SecurityTestSupport support) {
        this.support = support;
    }

    @Override
    public Reply post(URI uri, Map<String, String> headers, byte[] body, int maximum, DirectionPolicy policy) {
        String partner = policy.getPartner();
        if (uri.getPath().equals("/token")) {
            if (!headers.isEmpty()) { throw new AssertionError("Token 获取不能携带入站或业务 Token"); }
            JsonNode credentials = StrictJson.read(body);
            if (!credentials.path("client_id").asText().equals(partner + "-out-client")
                    || !credentials.path("client_secret").asText().equals(partner + "-out-secret")) {
                throw new AssertionError("出站凭证串用");
            }
            int count = tokenCalls.computeIfAbsent(partner, ignored -> new AtomicInteger()).incrementAndGet();
            if (failToken && partner.equals("thirdParty")) { return new Reply(503, SecretValues.utf8("{}")); }
            String response = "{\"token_type\":\"Bearer\",\"access_token\":\"" + partner + "-access-" + count
                    + "\",\"expires_in\":7200}";
            return new Reply(200, SecretValues.utf8(response));
        }
        int count = businessCalls.computeIfAbsent(partner, ignored -> new AtomicInteger()).incrementAndGet();
        if (policy.isTokenEnabled()) {
            authorizations.add(headers.get("Authorization"));
        }
        if (policy.isCryptoEnabled()) {
            nonces.add(StrictJson.read(body).path("nonce").asText());
        }
        if (rejectFirst && count == 1) { return new Reply(401, SecretValues.utf8("{\"code\":\"UNAUTHORIZED\"}")); }
        DirectionPolicy peer = support.peer(policy);
        byte[] plain = policy.isCryptoEnabled() ? support.envelopes.decrypt(peer, body) : body;
        byte[] response = policy.isCryptoEnabled() && !plaintextResponse ? support.envelopes.encrypt(peer, plain) : plain;
        return new Reply(businessStatus, response);
    }

    PartnerClientFactory factory() {
        return new PartnerClientFactory(support.registry,
                new OutboundTokenProvider(this, SecurityTestSupport.CLOCK, java.util.Collections.emptyMap()),
                support.envelopes, this);
    }
}
