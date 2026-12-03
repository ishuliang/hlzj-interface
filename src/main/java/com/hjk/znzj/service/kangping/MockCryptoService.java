package com.hjk.znzj.service.kangping;

import com.fasterxml.jackson.databind.JsonNode;

public interface MockCryptoService {
    JsonNode encryptResponse(JsonNode result);
}
