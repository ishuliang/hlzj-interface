package com.hjk.znzj.service.kangping;

import com.fasterxml.jackson.databind.JsonNode;

public interface MockCryptoService {
    JsonNode encrypt(String partner, String direction, JsonNode body);

}
