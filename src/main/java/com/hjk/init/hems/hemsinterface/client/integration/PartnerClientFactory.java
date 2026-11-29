package com.hjk.init.hems.hemsinterface.client.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.hjk.init.hems.hemsinterface.config.integration.SecurityRegistry;
import com.hjk.init.hems.hemsinterface.domain.bo.integration.DirectionPolicy;
import com.hjk.init.hems.hemsinterface.domain.bo.token.AccessToken;
import com.hjk.init.hems.hemsinterface.exceptions.integration.SecurityFailure;
import com.hjk.init.hems.hemsinterface.service.crypto.EnvelopeService;
import com.hjk.init.hems.hemsinterface.service.token.OutboundTokenProvider;
import com.hjk.init.hems.hemsinterface.util.integration.SecurityChecks;
import com.hjk.init.hems.hemsinterface.util.integration.StrictJson;
import java.net.URI;
import java.util.HashMap;
import java.util.Map;

public final class PartnerClientFactory {
    private final SecurityRegistry registry;
    private final OutboundTokenProvider tokens;
    private final EnvelopeService envelopes;
    private final PartnerTransport transport;

    public PartnerClientFactory(SecurityRegistry registry, OutboundTokenProvider tokens,
                                 EnvelopeService envelopes, PartnerTransport transport) {
        this.registry = registry;
        this.tokens = tokens;
        this.envelopes = envelopes;
        this.transport = transport;
    }

    public Operation bind(String partner, String operation, String relativePath,
                          boolean token, boolean crypto, boolean readOnly) {
        registry.operation(partner, operation);
        DirectionPolicy policy = registry.policy(partner, false);
        URI base = SecurityRegistry.validateHttpUrl(policy.getSettings().getBaseUrl());
        SecurityChecks.require(relativePath != null && relativePath.startsWith("/")
                && !relativePath.startsWith("//") && !relativePath.contains("\\"), "目标路径必须是本地相对路径");
        URI target = base.resolve(relativePath);
        SecurityChecks.require(base.getScheme().equals(target.getScheme()) && base.getAuthority().equals(target.getAuthority()),
                "目标地址不能改变已绑定系统");
        return new Operation(policy, target, token && policy.isTokenEnabled(), crypto && policy.isCryptoEnabled(), readOnly);
    }

    public final class Operation {
        private final DirectionPolicy policy;
        private final URI target;
        private final boolean token;
        private final boolean crypto;
        private final boolean readOnly;

        private Operation(DirectionPolicy policy, URI target, boolean token, boolean crypto, boolean readOnly) {
            this.policy = policy;
            this.target = target;
            this.token = token;
            this.crypto = crypto;
            this.readOnly = readOnly;
        }

        public JsonNode post(Object businessRequest) {
            byte[] plaintext = StrictJson.write(businessRequest);
            if (plaintext.length > policy.getMaxPlaintextBytes()) {
                throw SecurityFailure.tooLarge();
            }
            for (int attempt = 0; attempt < 2; attempt++) {
                AccessToken access = token ? tokens.get(policy) : null;
                Map<String, String> headers = new HashMap<>();
                if (access != null) {
                    headers.put("Authorization", access.type + " " + access.value);
                }
                byte[] body = crypto ? envelopes.encrypt(policy, plaintext) : plaintext;
                PartnerTransport.Reply response = transport.post(target, headers, body, policy.maxEnvelopeBytes(), policy);
                if (response.status == 401 && token) {
                    tokens.invalidate(policy, access);
                    if (readOnly && attempt == 0) {
                        continue;
                    }
                }
                return decode(response);
            }
            throw downstream();
        }

        private JsonNode decode(PartnerTransport.Reply response) {
            if (response.status == 401 || response.status == 403
                    || response.status < 200 || response.status >= 300 && response.status < 400) {
                throw downstream();
            }
            try {
                byte[] plaintext = crypto ? envelopes.decrypt(policy, response.body) : response.body;
                return StrictJson.read(plaintext);
            } catch (SecurityFailure failure) {
                throw downstream();
            }
        }

        private SecurityFailure downstream() {
            return new SecurityFailure(502, "DOWNSTREAM_ERROR", "目标系统调用失败或结果未知");
        }
    }
}
