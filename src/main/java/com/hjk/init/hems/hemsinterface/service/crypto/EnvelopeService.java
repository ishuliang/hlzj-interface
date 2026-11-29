package com.hjk.init.hems.hemsinterface.service.crypto;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.JsonNode;
import com.hjk.init.hems.hemsinterface.util.integration.SecretValues;
import com.hjk.init.hems.hemsinterface.domain.bo.integration.DirectionPolicy;
import com.hjk.init.hems.hemsinterface.exceptions.integration.SecurityFailure;
import com.hjk.init.hems.hemsinterface.repository.crypto.SecurityStateStore;
import com.hjk.init.hems.hemsinterface.util.crypto.Sm4GcmCipher;
import com.hjk.init.hems.hemsinterface.util.integration.StrictJson;
import java.nio.ByteBuffer;
import java.time.Clock;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

public final class EnvelopeService {
    private final Sm4GcmCipher cipher;
    private final SecurityStateStore state;
    private final Clock clock;

    public EnvelopeService(Sm4GcmCipher cipher, SecurityStateStore state, Clock clock) {
        this.cipher = cipher;
        this.state = state;
        this.clock = clock;
    }

    public byte[] encrypt(DirectionPolicy policy, byte[] plaintext) {
        if (plaintext.length > policy.getMaxPlaintextBytes()) {
            throw SecurityFailure.tooLarge();
        }
        StrictJson.read(plaintext);
        byte[] nonce = ByteBuffer.allocate(12).putInt((int) policy.getLocalInstanceId())
                .putLong(state.nextCounter(policy)).array();
        return encryptAt(policy, plaintext, nonce, Long.toString(clock.millis()));
    }

    byte[] encryptAt(DirectionPolicy policy, byte[] plaintext, byte[] nonce, String timestamp) {
        byte[] encrypted = cipher.transform(true, policy.getKey(), nonce, aad(timestamp), plaintext);
        Map<String, String> result = new LinkedHashMap<>();
        result.put("version", "1");
        result.put("alg", "SM4-GCM");
        result.put("timestamp", timestamp);
        result.put("nonce", Base64.getEncoder().encodeToString(nonce));
        result.put("ciphertext", Base64.getEncoder().encodeToString(Arrays.copyOf(encrypted, encrypted.length - 16)));
        result.put("tag", Base64.getEncoder().encodeToString(Arrays.copyOfRange(encrypted, encrypted.length - 16, encrypted.length)));
        return StrictJson.write(result);
    }

    public byte[] decrypt(DirectionPolicy policy, byte[] envelope) {
        if (envelope.length > policy.maxEnvelopeBytes()) {
            throw SecurityFailure.tooLarge();
        }
        JsonNode root = readEnvelope(envelope);
        checkFields(root);
        String timestamp = root.get("timestamp").textValue();
        byte[] nonce = decode(root.get("nonce").textValue(), 12);
        byte[] tag = decode(root.get("tag").textValue(), 16);
        byte[] ciphertext = decode(root.get("ciphertext").textValue(), policy.getMaxPlaintextBytes());
        if (nonce.length != 12 || tag.length != 16) {
            throw SecurityFailure.crypto();
        }
        long instance = Integer.toUnsignedLong(ByteBuffer.wrap(nonce).getInt());
        if (!policy.getPeerInstanceIds().contains(instance)) {
            throw SecurityFailure.crypto();
        }
        byte[] input = ByteBuffer.allocate(ciphertext.length + tag.length).put(ciphertext).put(tag).array();
        byte[] plaintext = cipher.transform(false, policy.getKey(), nonce, aad(timestamp), input);
        long now = clock.millis();
        if (Math.abs(now - Long.parseLong(timestamp)) > policy.getClockSkewMillis()) {
            throw new SecurityFailure(400, "REQUEST_EXPIRED", "请求已超出有效时间窗");
        }
        if (!state.acceptNonce(policy, nonce, now)) {
            throw new SecurityFailure(409, "REPLAY_DETECTED", "请求已被处理");
        }
        StrictJson.read(plaintext);
        return plaintext;
    }

    private void checkFields(JsonNode root) {
        String[] fields = {"version", "alg", "timestamp", "nonce", "ciphertext", "tag"};
        if (!root.isObject() || root.size() != fields.length) {
            throw SecurityFailure.crypto();
        }
        for (String field : fields) {
            if (!root.has(field) || !root.get(field).isTextual()) {
                throw SecurityFailure.crypto();
            }
        }
        if (!"1".equals(root.get("version").textValue()) || !"SM4-GCM".equals(root.get("alg").textValue())
                || !root.get("timestamp").textValue().matches("[1-9][0-9]{12}")) {
            throw SecurityFailure.crypto();
        }
    }

    private JsonNode readEnvelope(byte[] bytes) {
        try (JsonParser parser = StrictJson.MAPPER.getFactory().createParser(StrictJson.text(bytes))) {
            com.fasterxml.jackson.databind.node.ObjectNode root = StrictJson.MAPPER.createObjectNode();
            if (parser.nextToken() != JsonToken.START_OBJECT) { throw SecurityFailure.crypto(); }
            while (parser.nextToken() != JsonToken.END_OBJECT) {
                if (parser.currentToken() != JsonToken.FIELD_NAME || root.size() >= 6) { throw SecurityFailure.crypto(); }
                String name = parser.currentName();
                if (parser.nextToken() != JsonToken.VALUE_STRING) { throw SecurityFailure.crypto(); }
                root.put(name, parser.getText());
            }
            if (parser.nextToken() != null) { throw SecurityFailure.crypto(); }
            return root;
        } catch (java.io.IOException failure) {
            throw SecurityFailure.crypto();
        }
    }

    private byte[] decode(String value, int maximum) {
        if (value.length() > (maximum + 2) / 3 * 4) {
            throw SecurityFailure.tooLarge();
        }
        try {
            byte[] decoded = Base64.getDecoder().decode(value);
            if (decoded.length > maximum || !Base64.getEncoder().encodeToString(decoded).equals(value)) {
                throw SecurityFailure.crypto();
            }
            return decoded;
        } catch (IllegalArgumentException failure) {
            throw SecurityFailure.crypto();
        }
    }

    private byte[] aad(String timestamp) {
        return SecretValues.utf8("version=1\nalg=SM4-GCM\ntimestamp=" + timestamp);
    }
}
