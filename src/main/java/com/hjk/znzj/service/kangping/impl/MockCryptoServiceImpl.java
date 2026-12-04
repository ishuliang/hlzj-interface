package com.hjk.znzj.service.kangping.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.hjk.znzj.config.integration.SecurityRegistry;
import com.hjk.znzj.exception.SecurityFailure;
import com.hjk.znzj.model.integration.DirectionPolicy;
import com.hjk.znzj.service.crypto.EnvelopeService;
import com.hjk.znzj.service.kangping.MockCryptoService;
import com.hjk.znzj.util.integration.StrictJson;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

@Service("kangpingMockCryptoService")
public class MockCryptoServiceImpl implements MockCryptoService {
    private final ObjectProvider<SecurityRegistry> registries;
    private final ObjectProvider<EnvelopeService> envelopes;

    public MockCryptoServiceImpl(ObjectProvider<SecurityRegistry> registries,
                                 ObjectProvider<EnvelopeService> envelopes) {
        this.registries = registries;
        this.envelopes = envelopes;
    }

    @Override
    public JsonNode encrypt(String partner, String direction, JsonNode body) {
        boolean request = isRequest(direction);
        DirectionPolicy policy = policy(partner, request);
        EnvelopeService service = envelopeService();
        byte[] plaintext = StrictJson.write(body);
        return StrictJson.read(request ? service.encryptMockRequest(policy, plaintext)
                : service.encryptMockResponse(policy, plaintext));
    }

    private boolean isRequest(String direction) {
        if (!"request".equals(direction) && !"response".equals(direction)) {
            throw new SecurityFailure(400, "MOCK_CRYPTO_DIRECTION", "direction 只能为 request 或 response");
        }
        return "request".equals(direction);
    }

    private EnvelopeService envelopeService() {
        EnvelopeService service = envelopes.getIfAvailable();
        if (service == null) {
            throw new SecurityFailure(503, "MOCK_CRYPTO_UNAVAILABLE", "请先开启并配置 api-security");
        }
        return service;
    }

    private DirectionPolicy policy(String partner, boolean inbound) {
        SecurityRegistry registry = registries.getIfAvailable();
        if (registry == null) {
            throw new SecurityFailure(503, "MOCK_CRYPTO_UNAVAILABLE", "请先开启并配置 api-security");
        }
        if (!registry.snapshot().getPartners().containsKey(partner)) {
            throw new SecurityFailure(400, "MOCK_CRYPTO_PARTNER", "未配置指定对接方");
        }
        return registry.policy(partner, inbound);
    }

}
