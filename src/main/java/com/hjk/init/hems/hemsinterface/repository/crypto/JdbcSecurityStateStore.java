package com.hjk.init.hems.hemsinterface.repository.crypto;

import com.hjk.init.hems.hemsinterface.domain.bo.integration.DirectionPolicy;
import com.hjk.init.hems.hemsinterface.exceptions.integration.SecurityFailure;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.sql.DataSource;

public final class JdbcSecurityStateStore implements SecurityStateStore {
    private final DataSource dataSource;

    public JdbcSecurityStateStore(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public long nextCounter(DirectionPolicy policy) {
        String identity = identity(policy) + ":" + policy.getLocalInstanceId();
        return allocate(identity);
    }

    private long allocate(String identity) {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement update = connection.prepareStatement(
                        "UPDATE integration_security_counter SET counter_value=counter_value+1"
                                + " WHERE state_id=? AND counter_value>=0 AND counter_value<9223372036854775807")) {
                    update.setString(1, identity);
                    update.setQueryTimeout(5);
                    if (update.executeUpdate() != 1) {
                        throw SecurityFailure.unavailable();
                    }
                }
                long allocated = readCounter(connection, identity);
                connection.commit();
                return allocated;
            } catch (SQLException | RuntimeException failure) {
                connection.rollback();
                throw failure;
            }
        } catch (SQLException failure) {
            throw SecurityFailure.unavailable();
        }
    }

    private long readCounter(Connection connection, String identity) throws SQLException {
        try (PreparedStatement query = connection.prepareStatement(
                "SELECT counter_value FROM integration_security_counter WHERE state_id=?")) {
            query.setString(1, identity);
            try (ResultSet result = query.executeQuery()) {
                if (!result.next() || result.getLong(1) < 0) {
                    throw SecurityFailure.unavailable();
                }
                return result.getLong(1);
            }
        }
    }

    @Override
    public boolean acceptNonce(DirectionPolicy policy, byte[] nonce, long nowMillis) {
        String identity = identity(policy);
        StringBuilder representation = new StringBuilder();
        for (byte value : nonce) {
            representation.append(String.format("%02x", value & 255));
        }
        String encoded = representation.toString();
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                deleteExpired(connection, identity, encoded, nowMillis);
                try (PreparedStatement insert = connection.prepareStatement(
                        "INSERT INTO integration_security_replay (key_namespace, nonce_value, expires_at) VALUES (?, ?, ?)")) {
                    insert.setString(1, identity);
                    insert.setString(2, encoded);
                    insert.setLong(3, nowMillis + policy.getReplayRetentionMillis());
                    insert.executeUpdate();
                }
                connection.commit();
                return true;
            } catch (SQLException failure) {
                connection.rollback();
                if (isDuplicate(connection, identity, encoded)) {
                    return false;
                }
                throw SecurityFailure.unavailable();
            }
        } catch (SQLException failure) {
            throw SecurityFailure.unavailable();
        }
    }

    private void deleteExpired(Connection connection, String identity, String nonce, long now) throws SQLException {
        try (PreparedStatement delete = connection.prepareStatement(
                "DELETE FROM integration_security_replay WHERE key_namespace=? AND nonce_value=? AND expires_at<?")) {
            delete.setString(1, identity);
            delete.setString(2, nonce);
            delete.setLong(3, now);
            delete.executeUpdate();
        }
    }

    private boolean isDuplicate(Connection connection, String identity, String nonce) throws SQLException {
        try (PreparedStatement query = connection.prepareStatement(
                "SELECT nonce_value FROM integration_security_replay WHERE key_namespace=? AND nonce_value=?")) {
            query.setString(1, identity);
            query.setString(2, nonce);
            try (ResultSet result = query.executeQuery()) {
                return result.next();
            }
        }
    }

    public static String identity(DirectionPolicy policy) {
        return policy.getStateNamespace() + ":" + policy.getKeyNamespace();
    }

    public void cleanupExpired(long nowMillis) {
        try (Connection connection = dataSource.getConnection(); PreparedStatement delete = connection.prepareStatement(
                "DELETE FROM integration_security_replay WHERE expires_at<?")) {
            delete.setLong(1, nowMillis);
            delete.executeUpdate();
        } catch (SQLException failure) {
            throw SecurityFailure.unavailable();
        }
    }
}
