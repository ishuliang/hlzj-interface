package com.hjk.init.hems.hemsinterface.util.integration;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hjk.init.hems.hemsinterface.exceptions.integration.SecurityFailure;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

public final class StrictJson {
    public static final ObjectMapper MAPPER = new ObjectMapper()
            .enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);

    private StrictJson() {
    }

    public static JsonNode read(byte[] bytes) {
        try {
            JsonNode result = MAPPER.readTree(text(bytes));
            if (result == null) {
                throw SecurityFailure.crypto();
            }
            return result;
        } catch (IOException failure) {
            throw SecurityFailure.crypto();
        }
    }

    public static String text(byte[] bytes) {
        try {
            String text = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();
            if (text.startsWith("\ufeff")) { throw SecurityFailure.crypto(); }
            return text;
        } catch (CharacterCodingException failure) {
            throw SecurityFailure.crypto();
        }
    }

    public static byte[] write(Object value) {
        try {
            return MAPPER.writeValueAsBytes(value);
        } catch (IOException failure) {
            throw SecurityFailure.unavailable();
        }
    }

    public static <ValueType> ValueType copy(Object value, Class<ValueType> type) {
        try {
            return MAPPER.readValue(write(value), type);
        } catch (IOException failure) {
            throw new IllegalArgumentException("安全配置无法建立独立快照", failure);
        }
    }
}
