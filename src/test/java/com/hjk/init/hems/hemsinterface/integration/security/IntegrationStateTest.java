package com.hjk.init.hems.hemsinterface.integration.security;

import com.hjk.init.hems.hemsinterface.config.integration.IntegrationSecurityProperties;
import com.hjk.init.hems.hemsinterface.config.integration.SecurityRegistry;
import com.hjk.init.hems.hemsinterface.domain.bo.integration.DirectionPolicy;
import com.hjk.init.hems.hemsinterface.repository.crypto.JdbcSecurityStateStore;
import java.nio.ByteBuffer;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.HashSet;
import java.util.List;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class IntegrationStateTest {
    @Test
    public void fileBackedDatabaseSurvivesShutdownAndAllocatorRecreation() throws Exception {
        SecurityTestSupport support = new SecurityTestSupport();
        java.nio.file.Path directory = java.nio.file.Files.createTempDirectory(java.nio.file.Paths.get("target"), "nonce-state-");
        JdbcDataSource durable = new JdbcDataSource();
        durable.setURL("jdbc:h2:file:" + directory.resolve("state").toAbsolutePath().toString().replace('\\', '/'));
        DirectionPolicy policy = support.registry.policy("mainExam", true);
        try (Connection connection = durable.getConnection()) {
            connection.createStatement().execute("CREATE TABLE integration_security_counter (state_id VARCHAR(256) PRIMARY KEY,counter_value BIGINT)");
            java.sql.PreparedStatement insert = connection.prepareStatement("INSERT INTO integration_security_counter VALUES (?,0)");
            insert.setString(1, JdbcSecurityStateStore.identity(policy) + ":" + policy.getLocalInstanceId());
            insert.executeUpdate();
        }
        assertThat(new JdbcSecurityStateStore(durable).nextCounter(policy)).isEqualTo(1);
        try (Connection connection = durable.getConnection()) { connection.createStatement().execute("SHUTDOWN"); }
        assertThat(new JdbcSecurityStateStore(durable).nextCounter(policy)).isEqualTo(2);
        try (Connection connection = durable.getConnection()) { connection.createStatement().execute("SHUTDOWN"); }
    }

    @Test
    public void concurrentIndependentAllocatorsAndRestartNeverReuseCounters() throws Exception {
        SecurityTestSupport support = new SecurityTestSupport();
        DirectionPolicy policy = support.registry.policy("mainExam", true);
        ExecutorService executor = Executors.newFixedThreadPool(8);
        try {
            List<Callable<Long>> calls = new ArrayList<>();
            for (int index = 0; index < 80; index++) {
                calls.add(() -> new JdbcSecurityStateStore(support.database).nextCounter(policy));
            }
            HashSet<Long> values = new HashSet<>();
            for (Future<Long> future : executor.invokeAll(calls)) {
                values.add(future.get());
            }
            assertThat(values).hasSize(80);
            assertThat(new JdbcSecurityStateStore(support.database).nextCounter(policy)).isEqualTo(81);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    public void crossInstanceReplayRacesAdmitExactlyOneRequest() throws Exception {
        SecurityTestSupport support = new SecurityTestSupport();
        DirectionPolicy policy = support.registry.policy("mainExam", true);
        byte[] nonce = ByteBuffer.allocate(12).putInt(2).putLong(10).array();
        ExecutorService executor = Executors.newFixedThreadPool(6);
        try {
            List<Callable<Boolean>> calls = new ArrayList<>();
            for (int index = 0; index < 24; index++) {
                calls.add(() -> new JdbcSecurityStateStore(support.database)
                        .acceptNonce(policy, nonce, SecurityTestSupport.CLOCK.millis()));
            }
            int accepted = 0;
            for (Future<Boolean> future : executor.invokeAll(calls)) {
                accepted += future.get() ? 1 : 0;
            }
            assertThat(accepted).isEqualTo(1);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    public void missingCounterAndUnavailableStorageFailClosed() throws Exception {
        SecurityTestSupport support = new SecurityTestSupport();
        try (Connection connection = support.database.getConnection()) {
            connection.createStatement().executeUpdate("DELETE FROM integration_security_counter");
        }
        DirectionPolicy policy = support.registry.policy("mainExam", true);
        assertThatThrownBy(() -> support.state.nextCounter(policy)).hasMessage("安全服务暂不可用");
        JdbcDataSource missing = new JdbcDataSource();
        missing.setURL("jdbc:h2:mem:missing-security-schema");
        JdbcSecurityStateStore broken = new JdbcSecurityStateStore(missing);
        assertThatThrownBy(() -> broken.acceptNonce(policy, new byte[12], 0)).hasMessage("安全服务暂不可用");
    }

    @Test
    public void explicitSharedKeyUsesOneCounterAndOneReplayIdentityAcrossDirections() throws Exception {
        SecurityTestSupport support = new SecurityTestSupport();
        support.properties.getPartners().get("mainExam").getOutbound().getCrypto().setKeyHex(SecurityTestSupport.KEY);
        IntegrationSecurityProperties.NonceContext original = support.properties.getNonceContexts().get("mainExamin");
        support.properties.getNonceContexts().put("mainExamout", original);
        SecurityRegistry shared = new SecurityRegistry(support.properties);
        DirectionPolicy inbound = shared.policy("mainExam", true);
        DirectionPolicy outbound = shared.policy("mainExam", false);
        assertThat(support.state.nextCounter(inbound)).isEqualTo(1);
        assertThat(support.state.nextCounter(outbound)).isEqualTo(2);
        byte[] nonce = ByteBuffer.allocate(12).putInt(2).putLong(1).array();
        assertThat(support.state.acceptNonce(inbound, nonce, 100)).isTrue();
        assertThat(support.state.acceptNonce(outbound, nonce, 100)).isFalse();
    }
}
