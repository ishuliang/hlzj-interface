package com.hjk.init.hems.hemsinterface.integration.security;

import com.hjk.init.hems.hemsinterface.domain.dto.token.TokenRequest;
import com.hjk.init.hems.hemsinterface.config.integration.IntegrationSecurityProperties;
import com.hjk.init.hems.hemsinterface.util.integration.SecretValues;
import com.hjk.init.hems.hemsinterface.config.integration.SecurityRegistry;
import com.hjk.init.hems.hemsinterface.domain.bo.integration.DirectionPolicy;
import com.hjk.init.hems.hemsinterface.repository.crypto.JdbcSecurityStateStore;
import com.hjk.init.hems.hemsinterface.service.crypto.EnvelopeService;
import com.hjk.init.hems.hemsinterface.service.token.IntegrationTokenService;
import com.hjk.init.hems.hemsinterface.util.crypto.Sm4GcmCipher;
import com.hjk.init.hems.hemsinterface.util.integration.StrictJson;
import java.io.FileReader;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;
import org.h2.jdbcx.JdbcDataSource;
import org.h2.tools.RunScript;

public final class SecurityTestSupport {
    public static final String KEY = "0123456789abcdeffedcba9876543210";
    public static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-26T00:00:00Z"), ZoneOffset.UTC);
    final IntegrationSecurityProperties properties = new IntegrationSecurityProperties();
    final JdbcDataSource database = new JdbcDataSource();
    public final JdbcSecurityStateStore state;
    public SecurityRegistry registry;
    public final EnvelopeService envelopes;

    public SecurityTestSupport() throws Exception {
        properties.setEnabled(true);
        properties.setEnvironment("test");
        properties.getTokenService().setSigningKey("separate-signing-key-at-least-32-characters");
        addPartner("mainExam", 1, KEY, "1123456789abcdeffedcba9876543210");
        addPartner("thirdParty", 5, "2123456789abcdeffedcba9876543210", "3123456789abcdeffedcba9876543210");
        registry = new SecurityRegistry(properties);
        database.setURL("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
        try (Connection connection = database.getConnection(); FileReader schema = new FileReader("docs/integration-security/schema.sql")) {
            RunScript.execute(connection, schema);
        }
        state = new JdbcSecurityStateStore(database);
        for (String partner : properties.getPartners().keySet()) {
            provision(registry.policy(partner, true));
            provision(registry.policy(partner, false));
            provision(peer(registry.policy(partner, true)));
            provision(peer(registry.policy(partner, false)));
        }
        envelopes = new EnvelopeService(new Sm4GcmCipher(), state, CLOCK);
    }

    private void addPartner(String name, long instance, String inboundKey, String outboundKey) {
        IntegrationSecurityProperties.Partner partner = new IntegrationSecurityProperties.Partner();
        partner.setOperations(Arrays.asList(name + ".query", name + ".write"));
        configureDirection(name, "in", partner.getInbound(), instance, inboundKey);
        configureDirection(name, "out", partner.getOutbound(), instance + 2, outboundKey);
        IntegrationSecurityProperties.IssuedClient client = new IntegrationSecurityProperties.IssuedClient();
        client.setClientId(name + "-client");
        client.setClientSecret(name + "-in-secret");
        client.setPermissions(Collections.singletonList(name + ".query"));
        properties.getClients().add(client);
        properties.getPartners().put(name, partner);
    }

    private void configureDirection(String name, String direction, IntegrationSecurityProperties.Direction target,
                                     long instance, String key) {
        String context = name + direction;
        target.getToken().setEnabled(true);
        target.getCrypto().setEnabled(true);
        target.getCrypto().setKeyHex(key);
        target.getCrypto().setNonceContextRef(context);
        target.setBaseUrl("https://" + name.toLowerCase() + ".invalid");
        target.getToken().setEndpointUrl(target.getBaseUrl() + "/token");
        target.getToken().setClientId(name + "-out-client");
        target.getToken().setClientSecret(name + "-out-secret");
        IntegrationSecurityProperties.NonceContext nonce = new IntegrationSecurityProperties.NonceContext();
        nonce.setLocalInstanceId(instance);
        nonce.setPeerInstanceIds(Collections.singletonList(instance + 1));
        nonce.setStateNamespace(context);
        properties.getNonceContexts().put(context, nonce);
    }

    public DirectionPolicy peer(DirectionPolicy original) {
        IntegrationSecurityProperties copy = registry.snapshot();
        IntegrationSecurityProperties.NonceContext context = copy.getNonceContexts()
                .get(original.getSettings().getCrypto().getNonceContextRef());
        context.setLocalInstanceId(original.getPeerInstanceIds().iterator().next());
        context.setPeerInstanceIds(Collections.singletonList(original.getLocalInstanceId()));
        return new DirectionPolicy(original.getPartner(), original.isInbound(), original.getSettings(), copy);
    }

    void provision(DirectionPolicy policy) throws Exception {
        try (Connection connection = database.getConnection(); PreparedStatement insert = connection.prepareStatement(
                "INSERT INTO integration_security_counter (state_id,counter_value) VALUES (?,0)")) {
            insert.setString(1, JdbcSecurityStateStore.identity(policy) + ":" + policy.getLocalInstanceId());
            insert.executeUpdate();
        }
    }

    IntegrationTokenService tokens(Clock clock) {
        return new IntegrationTokenService(
                new com.hjk.init.hems.hemsinterface.config.token.TokenAuthenticationConfiguration()
                        .integrationClientAuthenticationManager(registry), codec(clock), registry, clock);
    }

    com.hjk.init.hems.hemsinterface.service.token.IntegrationJwtCodec codec(Clock clock) {
        return new com.hjk.init.hems.hemsinterface.service.token.IntegrationJwtCodec(registry, clock);
    }

    String token(String partner) {
        String request = "{\"grant_type\":\"client_credentials\",\"client_id\":\"" + partner
                + "-client\",\"client_secret\":\"" + partner + "-in-secret\"}";
        return (String) tokens(CLOCK).issue(StrictJson.copy(StrictJson.read(SecretValues.utf8(request)), TokenRequest.class)).get("access_token");
    }

    public static byte[] hex(String value) {
        byte[] result = new byte[value.length() / 2];
        for (int index = 0; index < result.length; index++) {
            result[index] = (byte) Integer.parseInt(value.substring(index * 2, index * 2 + 2), 16);
        }
        return result;
    }
}
