package com.hjk.init.hems.hemsinterface.integration.security;

import com.hjk.init.hems.hemsinterface.domain.dto.token.TokenRequest;
import com.hjk.init.hems.hemsinterface.util.integration.SecretValues;
import com.hjk.init.hems.hemsinterface.config.integration.SecurityRegistry;
import com.hjk.init.hems.hemsinterface.controller.token.IntegrationTokenController;
import com.hjk.init.hems.hemsinterface.domain.bo.integration.DirectionPolicy;
import com.hjk.init.hems.hemsinterface.exceptions.integration.SecurityFailure;
import com.hjk.init.hems.hemsinterface.service.token.IntegrationTokenService;
import com.hjk.init.hems.hemsinterface.util.integration.StrictJson;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import org.junit.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class IntegrationTokenTest {
    @Test
    public void rejectsNonStringFieldsAndLogsReasonsWithoutCredentials() throws Exception {
        SecurityTestSupport support = new SecurityTestSupport();
        ch.qos.logback.classic.Logger logger = (ch.qos.logback.classic.Logger)
                org.slf4j.LoggerFactory.getLogger("com.hjk.init.hems.hemsinterface");
        ch.qos.logback.classic.Level previous = logger.getLevel();
        ch.qos.logback.core.read.ListAppender<ch.qos.logback.classic.spi.ILoggingEvent> logs =
                new ch.qos.logback.core.read.ListAppender<>();
        logs.start();
        logger.setLevel(ch.qos.logback.classic.Level.INFO);
        logger.addAppender(logs);
        try (javax.validation.ValidatorFactory validation = javax.validation.Validation.buildDefaultValidatorFactory()) {
            IntegrationTokenController controller = new IntegrationTokenController(support.tokens(SecurityTestSupport.CLOCK),
                    validation.getValidator(), support.registry, SecurityTestSupport.CLOCK);
            org.springframework.mock.web.MockHttpServletRequest request = new org.springframework.mock.web.MockHttpServletRequest();
            String valid = "{\"grant_type\":\"client_credentials\",\"client_id\":\"mainExam-client\","
                    + "\"client_secret\":\"mainExam-in-secret\"}";
            for (String invalid : new String[]{"[]", "null", "{", valid.replace("\"mainExam-client\"", "123"),
                    valid.replace("\"mainExam-in-secret\"", "true"), valid.replace("client_credentials", "password"),
                    valid.replace("mainExam-client", "")}) {
                request.setContent(SecretValues.utf8(invalid));
                assertThat(controller.issue(request).getStatusCodeValue()).isEqualTo(400);
            }
            request.setContent(SecretValues.utf8(valid.replace("mainExam-in-secret", "")));
            org.springframework.http.ResponseEntity<?> invalidResponse = controller.issue(request);
            assertThat(invalidResponse.getStatusCodeValue()).isEqualTo(400);
            assertThat(((Map<?, ?>) invalidResponse.getBody()).get("message"))
                    .isEqualTo("Token 参数校验失败 constraints=[clientSecret:NotBlank]");
            request.setContent(SecretValues.utf8(valid.replace("mainExam-in-secret", "wrong-secret")));
            assertThat(controller.issue(request).getStatusCodeValue()).isEqualTo(401);
            request.setContent(SecretValues.utf8(valid));
            org.springframework.http.ResponseEntity<?> response = controller.issue(request);
            assertThat(response.getStatusCodeValue()).isEqualTo(200);
            String messages = logs.list.stream().map(ch.qos.logback.classic.spi.ILoggingEvent::getFormattedMessage)
                    .collect(java.util.stream.Collectors.joining("\n"));
            assertThat(messages).contains("field=client_id", "field=client_secret", "grantType:Pattern",
                    "clientId:NotBlank", "客户端凭据无效", "Token 签发成功");
            assertThat(messages).doesNotContain("mainExam-in-secret", "wrong-secret",
                    (String) ((Map<?, ?>) response.getBody()).get("access_token"));
        } finally {
            logger.detachAppender(logs);
            logger.setLevel(previous);
            logs.stop();
        }
    }

    @Test
    public void permissionsComeFromCurrentAccountsWithoutPartnerConfiguration() throws Exception {
        SecurityTestSupport support = new SecurityTestSupport();
        support.properties.getPartners().clear();
        support.registry = new SecurityRegistry(support.properties);
        org.springframework.security.oauth2.jwt.Jwt jwt = support.codec(SecurityTestSupport.CLOCK).decode(support.token("mainExam"));
        com.hjk.init.hems.hemsinterface.service.token.RegisteredClientJwtConverter converter =
                new com.hjk.init.hems.hemsinterface.service.token.RegisteredClientJwtConverter(support.registry);
        assertThat(converter.convert(jwt).getAuthorities()).extracting("authority").containsExactly("mainExam.query");
        assertThat(jwt.getClaims()).doesNotContainKeys("partner", "permissions");
        support.properties.getClients().get(0).setPermissions(java.util.Collections.emptyList());
        // The original registry keeps its snapshot; a reloaded registry applies revoked permissions to the same JWT.
        assertThat(converter.convert(jwt).getAuthorities()).hasSize(1);
        support.registry = new SecurityRegistry(support.properties);
        assertThat(new com.hjk.init.hems.hemsinterface.service.token.RegisteredClientJwtConverter(support.registry)
                .convert(jwt).getAuthorities()).isEmpty();
    }

    @Test
    public void tokenEndpointHasNoBearerCycleAndValidatesJsonInputAndRateLimit() throws Exception {
        SecurityTestSupport support = new SecurityTestSupport();
        javax.validation.ValidatorFactory validation = javax.validation.Validation.buildDefaultValidatorFactory();
        try {
            IntegrationTokenController controller = new IntegrationTokenController(support.tokens(SecurityTestSupport.CLOCK),
                    validation.getValidator(), support.registry, SecurityTestSupport.CLOCK);
            String credentials = "{\"grant_type\":\"client_credentials\",\"client_id\":\"mainExam-client\",\"client_secret\":\"mainExam-in-secret\"}";
            org.springframework.mock.web.MockHttpServletRequest request = new org.springframework.mock.web.MockHttpServletRequest();
            request.setContent(SecretValues.utf8(credentials));
            assertThat(controller.issue(request).getStatusCodeValue()).isEqualTo(200);
            request.setContent(SecretValues.utf8("{\"grant_type\":\"client_credentials\",\"client_id\":\"\",\"client_secret\":\"x\"}"));
            assertThat(controller.issue(request).getStatusCodeValue()).isEqualTo(400);
            request.setContent(SecretValues.utf8("{\"client_id\":\"a\",\"client_id\":\"b\"}"));
            assertThat(controller.issue(request).getStatusCodeValue()).isEqualTo(400);
            for (int attempt = 0; attempt < 60; attempt++) { controller.issue(request); }
            assertThat(controller.issue(request).getStatusCodeValue()).isEqualTo(429);
            request.setRemoteAddr("192.0.2.2");
            request.setContent(SecretValues.utf8(credentials));
            assertThat(controller.issue(request).getStatusCodeValue()).isEqualTo(200);
        } finally { validation.close(); }
    }

    @Test
    public void disabledTokenDoesNotDependOnItsCredentialsOrSigningKey() throws Exception {
        SecurityTestSupport support = new SecurityTestSupport();
        support.properties.setEnabled(false);
        support.properties.getPartners().values().forEach(partner -> {
            partner.getInbound().getToken().setEnabled(false);

        });
        support.properties.getClients().forEach(client -> client.setClientSecret(null));
        support.properties.getTokenService().setSigningKey(null);
        SecurityRegistry registry = new SecurityRegistry(support.properties);
        assertThat(registry.clients()).isEmpty();
        assertThat(support.properties.isEnabled()).isFalse();
    }

    @Test
    public void issuesRootProtocolFieldsAndAuthenticatesGloballyWithoutOperationClaims() throws Exception {
        SecurityTestSupport support = new SecurityTestSupport();
        IntegrationTokenService tokens = support.tokens(SecurityTestSupport.CLOCK);
        TokenRequest input = StrictJson.copy(StrictJson.read(SecretValues.utf8("{\"grant_type\":\"client_credentials\","
                + "\"client_id\":\"mainExam-client\",\"client_secret\":\"mainExam-in-secret\"}")), TokenRequest.class);
        Map<String, Object> response = tokens.issue(input);
        assertThat(response.get("code")).isEqualTo("200");
        assertThat(response.get("token_type")).isEqualTo("Bearer");
        assertThat(response.get("expires_in")).isEqualTo(7200L);
        assertThat(Instant.parse((String) response.get("expires_at")))
                .isEqualTo(SecurityTestSupport.CLOCK.instant().plusSeconds(7200));
        assertThat(response.get("expires_at_local").toString()).endsWith("+08:00");
        String token = (String) response.get("access_token");
        org.springframework.security.oauth2.jwt.Jwt jwt = support.codec(SecurityTestSupport.CLOCK).decode(token);
        assertThat(jwt.getSubject()).isEqualTo("mainExam-client");
        assertThat(new com.hjk.init.hems.hemsinterface.service.token.RegisteredClientJwtConverter(support.registry)
                .convert(jwt).isAuthenticated()).isTrue();
        assertThat(jwt.getClaims()).doesNotContainKey("operations");
        Clock expired = Clock.offset(SecurityTestSupport.CLOCK, Duration.ofSeconds(7200));
        assertThatThrownBy(() -> support.codec(expired).decode(token))
                .hasMessage("访问令牌无效或已过期");
    }

    @Test
    public void rejectsMissingForgedMalformedAndWrongAlgorithmTokens() throws Exception {
        SecurityTestSupport support = new SecurityTestSupport();
        IntegrationTokenService tokens = support.tokens(SecurityTestSupport.CLOCK);
        for (String invalid : new String[]{"anything", "a.b.c",
                "eyJhbGciOiJub25lIn0.e30.signature", support.token("mainExam") + "x"}) {
            assertThatThrownBy(() -> support.codec(SecurityTestSupport.CLOCK).decode(invalid))
                    .isInstanceOf(org.springframework.security.oauth2.jwt.JwtException.class).hasMessage("访问令牌无效或已过期");
        }
    }

    @Test
    public void rejectsWrongCredentialsDisabledClientsAndGrantWithoutAccountDisclosure() throws Exception {
        SecurityTestSupport support = new SecurityTestSupport();
        IntegrationTokenService tokens = support.tokens(SecurityTestSupport.CLOCK);
        for (String id : new String[]{"unknown", "mainExam-client"}) {
            TokenRequest input = StrictJson.copy(StrictJson.read(SecretValues.utf8("{\"grant_type\":\"client_credentials\",\"client_id\":\""
                    + id + "\",\"client_secret\":\"wrong\"}")), TokenRequest.class);
            assertThatThrownBy(() -> tokens.issue(input)).hasMessage("访问令牌无效或已过期");
        }
        support.properties.getClients().get(0).setEnabled(false);
        support.registry = new SecurityRegistry(support.properties);
        assertThatThrownBy(() -> support.token("mainExam")).hasMessage("访问令牌无效或已过期");
    }

    @Test
    public void validatesMissingConfigPermissionsSharedKeysAndSnapshotIsolation() throws Exception {
        SecurityTestSupport support = new SecurityTestSupport();
        DirectionPolicy captured = support.registry.policy("mainExam", true);
        support.properties.getPartners().get("mainExam").getInbound().getToken().setEnabled(false);
        captured.getSettings().getToken().setEnabled(false);
        assertThat(captured.isTokenEnabled()).isTrue();
        assertThat(captured.getSettings().getToken().isEnabled()).isTrue();
        support.properties.getPartners().get("mainExam").getInbound().getCrypto().setKeyHex("MISSING");
        assertThatThrownBy(() -> new SecurityRegistry(support.properties)).isInstanceOf(IllegalArgumentException.class);
        support.properties.getPartners().get("mainExam").getInbound().getCrypto().setKeyHex(SecurityTestSupport.KEY);
        support.properties.getPartners().get("thirdParty").getInbound().getCrypto().setKeyHex(SecurityTestSupport.KEY);
        assertThatThrownBy(() -> new SecurityRegistry(support.properties))
                .hasMessage("相同实际密钥必须共用持久化命名空间");
    }
}
