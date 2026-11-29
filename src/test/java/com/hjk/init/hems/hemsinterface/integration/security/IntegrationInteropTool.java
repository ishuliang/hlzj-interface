package com.hjk.init.hems.hemsinterface.integration.security;

import com.hjk.init.hems.hemsinterface.config.integration.IntegrationSecurityProperties;
import com.hjk.init.hems.hemsinterface.domain.bo.integration.DirectionPolicy;
import com.hjk.init.hems.hemsinterface.repository.crypto.JdbcSecurityStateStore;
import com.hjk.init.hems.hemsinterface.service.crypto.EnvelopeService;
import com.hjk.init.hems.hemsinterface.util.crypto.Sm4GcmCipher;
import com.hjk.init.hems.hemsinterface.util.integration.BoundedBody;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.Clock;
import java.util.Collections;
import org.h2.jdbcx.JdbcDataSource;
import org.springframework.core.env.StandardEnvironment;

public final class IntegrationInteropTool {
    private IntegrationInteropTool() { }

    public static void main(String[] arguments) throws Exception {
        StandardEnvironment environment = new StandardEnvironment();
        DirectionPolicy policy = policy(environment);
        Files.createDirectories(Paths.get("target"));
        JdbcDataSource database = new JdbcDataSource();
        database.setURL("jdbc:h2:file:./target/integration-client-state");
        if ("init".equals(arguments[0])) {
            initialize(database, policy);
            return;
        }
        JdbcSecurityStateStore state = new JdbcSecurityStateStore(database);
        EnvelopeService envelopes = new EnvelopeService(new Sm4GcmCipher(), state, Clock.systemUTC());
        byte[] input;
        try (java.io.InputStream stream = Files.newInputStream(Paths.get(arguments[1]))) {
            input = BoundedBody.read(stream, policy.maxEnvelopeBytes());
        }
        byte[] output = "encrypt".equals(arguments[0]) ? envelopes.encrypt(policy, input) : envelopes.decrypt(policy, input);
        Files.write(Paths.get(arguments[2]), output);
    }

    private static DirectionPolicy policy(StandardEnvironment environment) {
        IntegrationSecurityProperties properties = new IntegrationSecurityProperties();
        properties.setEnvironment(environment.getRequiredProperty("INTEROP_ENVIRONMENT"));
        IntegrationSecurityProperties.NonceContext nonce = new IntegrationSecurityProperties.NonceContext();
        nonce.setLocalInstanceId(Long.parseLong(environment.getRequiredProperty("INTEROP_LOCAL_INSTANCE_ID")));
        nonce.setPeerInstanceIds(Collections.singletonList(Long.parseLong(environment.getRequiredProperty("INTEROP_PEER_INSTANCE_ID"))));
        nonce.setStateNamespace(environment.getRequiredProperty("INTEROP_STATE_NAMESPACE"));
        properties.getNonceContexts().put("client", nonce);
        IntegrationSecurityProperties.Direction direction = new IntegrationSecurityProperties.Direction();
        direction.getCrypto().setEnabled(true);
        direction.getCrypto().setKeyHex(environment.getRequiredProperty("INTEROP_SM4_KEY_HEX"));
        direction.getCrypto().setNonceContextRef("client");
        return new DirectionPolicy("interop", false, direction, properties);
    }

    private static void initialize(JdbcDataSource database, DirectionPolicy policy) throws Exception {
        try (Connection connection = database.getConnection()) {
            connection.createStatement().execute("CREATE TABLE IF NOT EXISTS integration_security_counter"
                    + " (state_id VARCHAR(256) PRIMARY KEY,counter_value BIGINT NOT NULL)");
            connection.createStatement().execute("CREATE TABLE IF NOT EXISTS integration_security_replay"
                    + " (key_namespace VARCHAR(240),nonce_value VARCHAR(24),expires_at BIGINT,PRIMARY KEY(key_namespace,nonce_value))");
            try (PreparedStatement insert = connection.prepareStatement("INSERT INTO integration_security_counter VALUES (?,0)")) {
                insert.setString(1, JdbcSecurityStateStore.identity(policy) + ":" + policy.getLocalInstanceId());
                insert.executeUpdate();
            }
        }
    }
}
