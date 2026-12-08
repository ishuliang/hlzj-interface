package com.hjk.init.hems.hemsinterface.task.shijitan;

import com.hjk.init.hems.hemsinterface.service.shijitan.kangping.KangpingReportPullService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.time.LocalDate;

@Component("shijitanKangpingReportTask")
@Profile({"shijitan", "shijitan-dev"})
@ConditionalOnProperty(name = "shijitan.report-pull.enabled", havingValue = "true")
@EnableScheduling
public class KangpingReportTask {
    private final KangpingReportPullService service;

    public KangpingReportTask(KangpingReportPullService service) {
        this.service = service;
    }

//    @Scheduled(fixedDelayString = "${shijitan.report-pull.delay-ms:600000}")
    public void pullReport() {
        service.pull(LocalDate.now());
    }
}
