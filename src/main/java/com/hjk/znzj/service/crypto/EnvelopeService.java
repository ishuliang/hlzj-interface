package com.hjk.znzj.service.crypto;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.JsonNode;
import com.hjk.znzj.util.integration.SecretValues;
import com.hjk.znzj.model.integration.DirectionPolicy;
import com.hjk.znzj.exception.SecurityFailure;
import com.hjk.znzj.repository.crypto.SecurityStateStore;
import com.hjk.znzj.util.crypto.Sm4GcmCipher;
import com.hjk.znzj.util.integration.StrictJson;
import java.nio.ByteBuffer;
import java.time.Clock;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

public final class EnvelopeService {
    private final Sm4GcmCipher cipher;
    private final SecurityStateStore state;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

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
        byte[] nonce;
        if (policy.isRandomNonce()) {
            // 全部 96 位使用安全随机数，不拼接实例号，也不读取或记录计数器。
            nonce = new byte[12];
            random.nextBytes(nonce);
        } else {
            nonce = ByteBuffer.allocate(12).putInt((int) policy.getLocalInstanceId())
                    .putLong(state.nextCounter(policy)).array();
        }
        return encryptAt(policy, plaintext, nonce, Long.toString(clock.millis()));
    }

    byte[] encryptAt(DirectionPolicy policy, byte[] plaintext, byte[] nonce, String timestamp) {
        return encryptAt(policy, plaintext, nonce, timestamp, true);
    }

    /** 模拟三方响应：复用出站方向的密钥，使用客户端解密所期待的 response AAD。 */
    public byte[] encryptMockResponse(DirectionPolicy policy, byte[] plaintext) {
        if (policy.isInbound() || !policy.isCryptoEnabled() || !policy.isRandomNonce()) {
            throw new SecurityFailure(503, "MOCK_CRYPTO_UNAVAILABLE", "Mock 响应加密需要启用三方出站随机 nonce 模式");
        }
        if (plaintext.length > policy.getMaxPlaintextBytes()) {
            throw SecurityFailure.tooLarge();
        }
        StrictJson.read(plaintext);
        byte[] nonce = new byte[12];
        random.nextBytes(nonce);
        return encryptAt(policy, plaintext, nonce, Long.toString(clock.millis()), false);
    }

    /** 模拟对方发来的请求，使用入站密钥和 request AAD。 */
    public byte[] encryptMockRequest(DirectionPolicy policy, byte[] plaintext) {
        requireMockPolicy(policy);
        if (!policy.isInbound()) {
            throw new SecurityFailure(400, "MOCK_CRYPTO_DIRECTION", "生成请求信封需要入站策略");
        }
        if (plaintext.length > policy.getMaxPlaintextBytes()) {
            throw SecurityFailure.tooLarge();
        }
        StrictJson.read(plaintext);
        byte[] nonce = new byte[12];
        random.nextBytes(nonce);
        return encryptAt(policy, plaintext, nonce, Long.toString(clock.millis()), false);
    }

    /** 调试解密不消耗业务防重放记录，也不检查时间窗；仍完整校验认证标签。 */
    public byte[] decryptMock(DirectionPolicy policy, byte[] envelope) {
        requireMockPolicy(policy);
        return decrypt(policy, envelope, false);
    }

    private void requireMockPolicy(DirectionPolicy policy) {
        if (!policy.isCryptoEnabled() || !policy.isRandomNonce()) {
            throw new SecurityFailure(503, "MOCK_CRYPTO_UNAVAILABLE", "Mock 加解密需要启用随机 nonce 加密模式");
        }
    }

    private byte[] encryptAt(DirectionPolicy policy, byte[] plaintext, byte[] nonce, String timestamp,
                             boolean localEncryptionDirection) {
        byte[] encrypted = cipher.transform(true, policy.getKey(), nonce,
                aad(policy, timestamp, localEncryptionDirection), plaintext);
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
        return decrypt(policy, envelope, true);
    }

    private byte[] decrypt(DirectionPolicy policy, byte[] envelope, boolean validateState) {
        if (envelope.length > policy.maxEnvelopeBytes()) {
            throw SecurityFailure.tooLarge();
        }
        JsonNode root = readEnvelope(envelope);
        checkFields(policy, root);
        String timestamp = root.get("timestamp").textValue();
        byte[] nonce = decode(root.get("nonce").textValue(), 12);
        byte[] tag = decode(root.get("tag").textValue(), 16);
        byte[] ciphertext = decode(root.get("ciphertext").textValue(), policy.getMaxPlaintextBytes());
        if (nonce.length != 12 || tag.length != 16) {
            throw SecurityFailure.crypto();
        }
        if (!policy.isRandomNonce()) {
            long instance = Integer.toUnsignedLong(ByteBuffer.wrap(nonce).getInt());
            if (!policy.getPeerInstanceIds().contains(instance)) {
                throw SecurityFailure.crypto();
            }
        }
        byte[] input = ByteBuffer.allocate(ciphertext.length + tag.length).put(ciphertext).put(tag).array();
        byte[] plaintext = cipher.transform(false, policy.getKey(), nonce, aad(policy, timestamp, false), input);
        long now = clock.millis();
        if (validateState && policy.isTimestampValidationEnabled()
                && Math.abs(now - Long.parseLong(timestamp)) > policy.getClockSkewMillis()) {
            throw new SecurityFailure(400, "REQUEST_EXPIRED", "请求已超出有效时间窗");
        }
        if (validateState && policy.isReplayProtectionEnabled() && !state.acceptNonce(policy, nonce, now)) {
            throw new SecurityFailure(409, "REPLAY_DETECTED", "请求已被处理");
        }
        StrictJson.read(plaintext);
        return plaintext;
    }

    private void checkFields(DirectionPolicy policy, JsonNode root) {
        String[] fields = {"version", "alg", "timestamp", "nonce", "ciphertext", "tag"};
        if (!root.isObject() || root.size() != fields.length) {
            throw SecurityFailure.crypto();
        }
        for (String field : fields) {
            if (!root.has(field) || !root.get(field).isTextual()) {
                throw SecurityFailure.crypto();
            }
        }
        if (!"1".equals(root.get("version").textValue()) || !"SM4-GCM".equals(root.get("alg").textValue())) {
            throw SecurityFailure.crypto();
        }
        if (policy.isTimestampValidationEnabled()
                && !root.get("timestamp").textValue().matches("[1-9][0-9]{12}")) {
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

    private byte[] aad(DirectionPolicy policy, String timestamp, boolean encrypt) {
        String metadata = "version=1\nalg=SM4-GCM\ntimestamp=" + timestamp;
        if (policy.isRandomNonce()) {
            // 随机 nonce 不携带实例号；将方向绑定到认证标签，避免请求密文被反射成响应。
            boolean request = encrypt != policy.isInbound();
            metadata += "\ndirection=" + (request ? "request" : "response");
        }
        return SecretValues.utf8(metadata);
    }
}
