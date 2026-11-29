package com.hjk.init.hems.hemsinterface.task.common;

import com.hjk.init.hems.hemsinterface.service.common.SyncConclusionSevereLevel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * common医院结论重症级别同步任务。
 */
@Slf4j
@Component("commonConclusionSevereLevelSyncTask")
@ConditionalOnExpression("'${hospital.name}' == 'common' && '${spring.datasource.wj.enabled:true}' == 'true'")
public class ConclusionSevereLevelSyncTask {

    private final AtomicBoolean running = new AtomicBoolean(false);

    @Resource(name = "commonSyncConclusionSevereLevel")
    private SyncConclusionSevereLevel syncConclusionSevereLevel;

    /**
     * 每小时整点同步一次；cron可通过配置覆盖。
     */
    @Scheduled(cron = "${common.sync.conclusion-severe-level.cron:0 0 * * * ?}")
    public void sync() {
        if (!running.compareAndSet(false, true)) {
            log.warn("结论重症级别同步任务仍在执行，本轮调度跳过");
            return;
        }

        try {
            log.info("结论重症级别同步任务开始");
            syncConclusionSevereLevel.execute();
        } catch (Exception e) {
            log.error("结论重症级别同步任务执行失败", e);
        } finally {
            running.set(false);
        }
    }
}
