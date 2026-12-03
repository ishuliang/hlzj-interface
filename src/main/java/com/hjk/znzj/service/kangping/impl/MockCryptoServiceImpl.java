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
    public JsonNode encryptResponse(JsonNode result) {
        SecurityRegistry registry = registries.getIfAvailable();
        EnvelopeService envelopeService = envelopes.getIfAvailable();
        if (registry == null || envelopeService == null) {
            throw new SecurityFailure(503, "MOCK_CRYPTO_UNAVAILABLE", "请先开启并配置 api-security 三方出站加密");
        }
        DirectionPolicy policy;
        try {
            policy = registry.policy("thirdParty", false);
        } catch (IllegalArgumentException missingPartner) {
            throw new SecurityFailure(503, "MOCK_CRYPTO_UNAVAILABLE", "未配置 thirdParty 三方出站加密策略");
        }
        // 直接返回完整信封，不添加业务包装，也不提前解密消耗防重放记录。
        return StrictJson.read(envelopeService.encryptMockResponse(policy, StrictJson.write(result)));
    }
}
