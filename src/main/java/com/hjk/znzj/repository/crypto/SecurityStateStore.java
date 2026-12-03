package com.hjk.znzj.repository.crypto;

import com.hjk.znzj.model.integration.DirectionPolicy;

public interface SecurityStateStore {
    long nextCounter(DirectionPolicy policy);
    boolean acceptNonce(DirectionPolicy policy, byte[] nonce, long nowMillis);
    default void cleanupExpired(long nowMillis) { }
}
