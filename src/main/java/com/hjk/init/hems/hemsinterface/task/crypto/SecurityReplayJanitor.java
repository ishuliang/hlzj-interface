package com.hjk.init.hems.hemsinterface.task.crypto;

import com.hjk.init.hems.hemsinterface.exceptions.integration.SecurityFailure;
import com.hjk.init.hems.hemsinterface.repository.crypto.JdbcSecurityStateStore;
import com.hjk.init.hems.hemsinterface.repository.crypto.SecurityStateStore;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SecurityReplayJanitor implements AutoCloseable {
    private static final Logger LOG = LoggerFactory.getLogger(SecurityReplayJanitor.class);
    private final ScheduledExecutorService scheduler;

    public SecurityReplayJanitor(SecurityStateStore state) {
        scheduler = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "integration-security-replay-cleanup");
            thread.setDaemon(true);
            return thread;
        });
        if (state instanceof JdbcSecurityStateStore) {
            scheduler.scheduleWithFixedDelay(() -> {
                try {
                    ((JdbcSecurityStateStore) state).cleanupExpired(System.currentTimeMillis());
                } catch (SecurityFailure failure) {
                    LOG.warn("安全重放记录清理失败，存储不可用时请求仍拒绝处理");
                }
            }, 60, 60, TimeUnit.SECONDS);
        }
    }

    @Override
    public void close() {
        scheduler.shutdownNow();
    }
}
