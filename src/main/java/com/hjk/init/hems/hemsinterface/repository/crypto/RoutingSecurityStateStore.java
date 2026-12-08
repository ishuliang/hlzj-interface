package com.hjk.init.hems.hemsinterface.repository.crypto;

import com.hjk.init.hems.hemsinterface.exceptions.SecurityFailure;
import com.hjk.init.hems.hemsinterface.domain.integration.DirectionPolicy;

/** 各方向单独选择随机 nonce 或原持久化序号方案。 */
public final class RoutingSecurityStateStore implements SecurityStateStore {
    private final SecurityStateStore persistent;
    private final SecurityStateStore random = new InMemoryReplayStateStore();

    public RoutingSecurityStateStore(SecurityStateStore persistent) {
        this.persistent = persistent;
    }

    private SecurityStateStore delegate(DirectionPolicy policy) {
        if (policy.isRandomNonce()) {
            return random;
        }
        if (persistent == null) {
            throw SecurityFailure.unavailable();
        }
        return persistent;
    }

    @Override
    public long nextCounter(DirectionPolicy policy) {
        return delegate(policy).nextCounter(policy);
    }

    @Override
    public boolean acceptNonce(DirectionPolicy policy, byte[] nonce, long nowMillis) {
        return delegate(policy).acceptNonce(policy, nonce, nowMillis);
    }

    @Override
    public void cleanupExpired(long nowMillis) {
        random.cleanupExpired(nowMillis);
        if (persistent != null) {
            persistent.cleanupExpired(nowMillis);
        }
    }
}
