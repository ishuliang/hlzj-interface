package com.hjk.init.hems.hemsinterface.repository.crypto;

import com.hjk.init.hems.hemsinterface.exceptions.SecurityFailure;
import com.hjk.init.hems.hemsinterface.domain.integration.DirectionPolicy;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

/** 随机 nonce 不记录出站状态；响应防重放仅在当前进程内存中保留有效时间窗。 */
public final class InMemoryReplayStateStore implements SecurityStateStore {
    private static final int MAX_ENTRIES = 100000;
    private final Map<String, Long> received = new HashMap<>();

    @Override
    public long nextCounter(DirectionPolicy policy) {
        // 随机模式不能误用序号，更不能在切换存储时返回一个可重复的默认值。
        throw SecurityFailure.unavailable();
    }

    @Override
    public synchronized boolean acceptNonce(DirectionPolicy policy, byte[] nonce, long nowMillis) {
        String identity = policy.getStateNamespace() + ":" + policy.getKeyNamespace() + ":"
                + Base64.getEncoder().encodeToString(nonce);
        Long expiresAt = received.get(identity);
        if (expiresAt != null && expiresAt >= nowMillis) {
            return false;
        }
        if (received.size() >= MAX_ENTRIES) {
            cleanupExpired(nowMillis);
            // 不通过淘汰仍有效的记录腾空间，防止已接收响应再次通过校验。
            if (received.size() >= MAX_ENTRIES) {
                throw SecurityFailure.unavailable();
            }
        }
        received.put(identity, nowMillis + policy.getReplayRetentionMillis());
        return true;
    }

    @Override
    public synchronized void cleanupExpired(long nowMillis) {
        received.entrySet().removeIf(entry -> entry.getValue() < nowMillis);
    }
}
