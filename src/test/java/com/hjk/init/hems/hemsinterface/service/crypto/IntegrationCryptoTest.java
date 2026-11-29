package com.hjk.init.hems.hemsinterface.service.crypto;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.hjk.init.hems.hemsinterface.util.integration.SecretValues;
import com.hjk.init.hems.hemsinterface.domain.bo.integration.DirectionPolicy;
import com.hjk.init.hems.hemsinterface.exceptions.integration.SecurityFailure;
import com.hjk.init.hems.hemsinterface.integration.security.SecurityTestSupport;
import com.hjk.init.hems.hemsinterface.util.crypto.Sm4GcmCipher;
import com.hjk.init.hems.hemsinterface.util.integration.StrictJson;
import java.nio.ByteBuffer;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import org.junit.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class IntegrationCryptoTest {
    @Test
    public void matchesRfc8998WithAuthenticatedAdditionalData() {
        byte[] plaintext = SecurityTestSupport.hex("AAAAAAAAAAAAAAAABBBBBBBBBBBBBBBBCCCCCCCCCCCCCCCCDDDDDDDDDDDDDDDD"
                + "EEEEEEEEEEEEEEEEFFFFFFFFFFFFFFFFEEEEEEEEEEEEEEEEAAAAAAAAAAAAAAAA");
        byte[] key = SecurityTestSupport.hex(SecurityTestSupport.KEY);
        byte[] nonce = SecurityTestSupport.hex("00001234567800000000ABCD");
        byte[] aad = SecurityTestSupport.hex("FEEDFACEDEADBEEFFEEDFACEDEADBEEFABADDAD2");
        byte[] expected = SecurityTestSupport.hex("17F399F08C67D5EE19D0DC9969C4BB7D5FD46FD3756489069157B282BB200735"
                + "D82710CA5C22F0CCFA7CBF93D496AC15A56834CBCF98C397B4024A2691233B8D83DE3541E4C2B58177E065A9BF7B62EC");
        Sm4GcmCipher cipher = new Sm4GcmCipher();
        assertThat(cipher.transform(true, key, nonce, aad, plaintext)).isEqualTo(expected);
        assertThat(cipher.transform(false, key, nonce, aad, expected)).isEqualTo(plaintext);
    }

    @Test
    public void matchesBothApplicationVectorsExactly() throws Exception {
        SecurityTestSupport support = new SecurityTestSupport();
        DirectionPolicy policy = support.registry.policy("mainExam", true);
        String request = "{\"startDate\":\"2026-11-26 00:00:00\",\"endDate\":\"2026-11-26 23:59:59\",\"state\":1,\"assignState\":1}";
        JsonNode encrypted = StrictJson.read(support.envelopes.encryptAt(policy, SecretValues.utf8(request),
                Base64.getDecoder().decode("AAAAAQAAAAAAAAAB"), "1795651200000"));
        assertThat(encrypted.path("ciphertext").asText()).isEqualTo("UtpKtlzFC92pp2QT9tfnpbtyk24MHbrjzcyo4sePNtd0XQjQ1hHunYtraH4+jBuG5RfRWY5qc5UfH6V8fy0OS6k2SdoT2oiEXHivRTmLNmZ1uRjsjyrocdX8hw8v");
        assertThat(encrypted.path("tag").asText()).isEqualTo("87x666k30hRTaSg56zFnvQ==");
        String response = "{\"code\":200,\"message\":\"操作成功\",\"rsp\":[{\"patientCode\":\"string\"}]}";
        encrypted = StrictJson.read(support.envelopes.encryptAt(policy, SecretValues.utf8(response),
                Base64.getDecoder().decode("AAAAAgAAAAAAAAAB"), "1795651200100"));
        assertThat(encrypted.path("ciphertext").asText()).isEqualTo("DLk/La7qfMcuaHwU/cShRZc3TfAGmnxLvK++UqVLpEoC5z913NTxSVssSLnL08nCQPxVXdw2Y2PsjfXZD4iEcQuf7/uGBw==");
        assertThat(encrypted.path("tag").asText()).isEqualTo("RXvMhVEodLCFUYgzF1CTTw==");
    }

    @Test
    public void rejectsTamperingAndDoesNotReserveUnauthenticatedNonce() throws Exception {
        SecurityTestSupport support = new SecurityTestSupport();
        DirectionPolicy policy = support.registry.policy("mainExam", true);
        byte[] plaintext = SecretValues.utf8("{\"中文\":null,\"nested\":[{\"a\":1}]}");
        byte[] valid = support.envelopes.encrypt(support.peer(policy), plaintext);
        for (String field : new String[]{"ciphertext", "tag", "nonce", "timestamp", "version", "alg"}) {
            ObjectNode altered = (ObjectNode) StrictJson.read(valid);
            altered.put(field, "timestamp".equals(field) ? "1795651200001" : "AAAA");
            assertThatThrownBy(() -> support.envelopes.decrypt(policy, StrictJson.write(altered)))
                    .isInstanceOf(SecurityFailure.class);
        }
        assertThat(support.envelopes.decrypt(policy, valid)).isEqualTo(plaintext);
        assertThatThrownBy(() -> support.envelopes.decrypt(policy, valid))
                .isInstanceOf(SecurityFailure.class).hasMessage("请求已被处理");
    }

    @Test
    public void rejectsAmbiguousMalformedOversizedAndReflectedMessages() throws Exception {
        SecurityTestSupport support = new SecurityTestSupport();
        DirectionPolicy policy = support.registry.policy("mainExam", true);
        byte[] reflected = support.envelopes.encrypt(policy, SecretValues.utf8("{}"));
        assertThatThrownBy(() -> support.envelopes.decrypt(policy, reflected)).isInstanceOf(SecurityFailure.class);
        for (String malformed : new String[]{"{}", "{\"version\":\"1\",\"version\":\"1\"}", "{} {}", "\ufeff{}"}) {
            assertThatThrownBy(() -> support.envelopes.decrypt(policy, SecretValues.utf8(malformed)))
                    .isInstanceOf(SecurityFailure.class);
        }
        assertThatThrownBy(() -> support.envelopes.decrypt(policy, new byte[policy.maxEnvelopeBytes() + 1]))
                .isInstanceOf(SecurityFailure.class).hasMessage("报文超过大小限制");
    }

    @Test
    public void acceptsTimeWindowBoundaryButRejectsExpiredAuthenticatedMessages() throws Exception {
        SecurityTestSupport support = new SecurityTestSupport();
        DirectionPolicy policy = support.registry.policy("mainExam", true);
        byte[] valid = support.envelopes.encrypt(support.peer(policy), SecretValues.utf8("{}"));
        Clock edge = Clock.fixed(Instant.ofEpochMilli(SecurityTestSupport.CLOCK.millis() + 300000), ZoneOffset.UTC);
        EnvelopeService receiver = new EnvelopeService(new Sm4GcmCipher(), support.state, edge);
        assertThat(receiver.decrypt(policy, valid)).isEqualTo(SecretValues.utf8("{}"));
        Clock expired = Clock.offset(edge, java.time.Duration.ofMillis(1));
        EnvelopeService late = new EnvelopeService(new Sm4GcmCipher(), support.state, expired);
        assertThatThrownBy(() -> late.decrypt(policy, valid)).hasMessage("请求已超出有效时间窗");
    }

    @Test
    public void validatesAllSixFieldTypesAndCanonicalBase64() throws Exception {
        SecurityTestSupport support = new SecurityTestSupport();
        DirectionPolicy policy = support.registry.policy("mainExam", true);
        byte[] valid = support.envelopes.encrypt(support.peer(policy), SecretValues.utf8("{}"));
        for (String field : new String[]{"version", "alg", "timestamp", "nonce", "ciphertext", "tag"}) {
            ObjectNode missing = (ObjectNode) StrictJson.read(valid);
            missing.remove(field);
            assertThatThrownBy(() -> support.envelopes.decrypt(policy, StrictJson.write(missing))).isInstanceOf(SecurityFailure.class);
            ObjectNode wrongType = (ObjectNode) StrictJson.read(valid);
            wrongType.put(field, 1);
            assertThatThrownBy(() -> support.envelopes.decrypt(policy, StrictJson.write(wrongType))).isInstanceOf(SecurityFailure.class);
        }
        ObjectNode extra = (ObjectNode) StrictJson.read(valid);
        extra.put("keyId", "forbidden");
        assertThatThrownBy(() -> support.envelopes.decrypt(policy, StrictJson.write(extra))).isInstanceOf(SecurityFailure.class);
        extra.remove("keyId");
        extra.put("tag", extra.get("tag").asText().replace("=", ""));
        assertThatThrownBy(() -> support.envelopes.decrypt(policy, StrictJson.write(extra))).isInstanceOf(SecurityFailure.class);
        byte[] invalidNonce = ByteBuffer.allocate(12).putInt(99).putLong(1).array();
        extra.put("nonce", Base64.getEncoder().encodeToString(invalidNonce));
        assertThatThrownBy(() -> support.envelopes.decrypt(policy, StrictJson.write(extra))).isInstanceOf(SecurityFailure.class);
    }
}
