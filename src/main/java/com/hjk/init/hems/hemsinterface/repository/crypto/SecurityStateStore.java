package com.hjk.init.hems.hemsinterface.repository.crypto;

import com.hjk.init.hems.hemsinterface.domain.integration.DirectionPolicy;

public interface SecurityStateStore {
    long nextCounter(DirectionPolicy policy);

    boolean acceptNonce(DirectionPolicy policy, byte[] nonce, long nowMillis);

    default void cleanupExpired(long nowMillis) {
    }
}
