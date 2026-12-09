package com.hjk.init.hems.hemsinterface.task.shijitan;

import com.hjk.init.hems.hemsinterface.service.shijitan.kangping.KangpingUserDictSyncService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Profile({"shijitan", "shijitan-dev"})
@EnableScheduling
public class KangpingUserDictTask {
    private final KangpingUserDictSyncService service;
    private final boolean enabled;

    public KangpingUserDictTask(KangpingUserDictSyncService service,
                                @Value("${shijitan.user-dict-sync.enabled:false}") boolean enabled) {
        this.service = service;
        this.enabled = enabled;
    }

    @Scheduled(cron = "${shijitan.user-dict-sync.cron:0 0 2 * * ?}")
    public void userDictSync() {
        if (!enabled) {
            return;
        }
        runNow();
    }

    public void runNow() {
        service.syncUserDict();
    }
}
