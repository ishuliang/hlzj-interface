package com.hjk.init.hems.hemsinterface.task.common;



import com.hjk.init.hems.hemsinterface.config.OccupationalSyncSwitch;
import com.hjk.init.hems.hemsinterface.service.common.OccupationalDictionarySyncService;
import com.hjk.init.hems.hemsinterface.service.common.PatientExamResultDataEntry;
import com.hjk.init.hems.hemsinterface.service.common.SyncConclusionDict;
import com.hjk.init.hems.hemsinterface.service.common.SyncUserDict;
import com.hjk.init.hems.hemsinterface.util.DateUtil8;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

@Component
@EnableScheduling
@Slf4j
@Configuration
@ConditionalOnExpression("'${hospital.name}' == 'common' && '${spring.datasource.wj.enabled:true}' == 'true'")
public class ReportSyncTask {

    @Value("${spring.profiles.active}")
    private String env;

    @Resource(name = "commonPatientExamResultDataEntry")
    private PatientExamResultDataEntry patientExamResultDataEntry;

    @Resource(name = "commonSyncConclusionDict")
    private SyncConclusionDict syncConclusionDict;

    @Resource(name = "commonSyncUserDict")
    private SyncUserDict syncUserDict;

    @Resource(name = "commonOccupationalDictionarySync")
    private OccupationalDictionarySyncService occupationalDictionarySyncService;

    @Resource
    private OccupationalSyncSwitch occupationalSyncSwitch;

    /**
     * 每天凌晨1点30分同步职业健康基础字典（F08-I01）。
     *
     * <p>cron 固定写死，不通过配置项下发；是否真正执行由总开关 {@code occupational.enabled} 决定，
     * 关闭时直接返回，不访问体软 wj 库。</p>
     */
    @Scheduled(cron = "0 30 1 * * ?")
    public void pullOccupationalDictionary() {
        if (!occupationalSyncSwitch.isEnabled()) {
            log.info("职业健康基础字典定时同步跳过：开关[occupational.enabled]未开启");
            return;
        }
        Long start = System.currentTimeMillis();
        log.info("同步职业健康基础字典定时任务执行：" + DateUtil8.getNowTime_EN());
        occupationalDictionarySyncService.execute();
        log.info("同步职业健康基础字典定时任务结束：" + DateUtil8.getNowTime_EN() + "耗时：" + (System.currentTimeMillis() - start));
    }

    /**
     * 每天凌晨2点同步
     */
    @Scheduled(cron = "0 0 2 * * ?")
//    @Scheduled(fixedDelay = 60000)
//    public void conclusionDictSync() {
//        log.info("同步结论字典信息定时任务执行：" + DateUtil8.getNowTime_EN());
//        syncConclusionDict.execute();
//    }


    /**
     * 每1分钟同步一次
     */
    @Scheduled(cron = "0 0/1 * * * ? ")
    public void pullReport() {
        Long start = System.currentTimeMillis();
        log.info("拉取报告定时任务执行：" + DateUtil8.getNowTime_EN());
        try {
            patientExamResultDataEntry.execute(4);
            log.info("拉取报告定时任务结束：" + DateUtil8.getNowTime_EN() + "耗时：" + (System.currentTimeMillis() - start));
        } catch (Exception e) {
            // 异常不能只抛给调度框架，否则业务侧只剩一行框架日志、无从感知
            log.error("拉取报告定时任务异常退出：" + DateUtil8.getNowTime_EN()
                    + "耗时：" + (System.currentTimeMillis() - start), e);
        }
    }

    /**
     * 每两天同步一次体软状态为6、8、9的报告
     */
    @Scheduled(cron = "0 0 0 */2 * ? ")
    public void pullFinalReport() {
        Long start = System.currentTimeMillis();
        log.info("拉取体软状态6、8、9报告定时任务执行：" + DateUtil8.getNowTime_EN());
        try {
            // 调用executeFinalReport方法拉取状态为6、8、9的报告
            patientExamResultDataEntry.executeFinalReport();
            log.info("拉取体软状态6、8、9报告定时任务结束：" + DateUtil8.getNowTime_EN() + "耗时：" + (System.currentTimeMillis() - start));
        } catch (Exception e) {
            // 异常不能只抛给调度框架，否则业务侧只剩一行框架日志、无从感知
            log.error("拉取体软状态6、8、9报告定时任务异常退出：" + DateUtil8.getNowTime_EN()
                    + "耗时：" + (System.currentTimeMillis() - start), e);
        }
    }

    /**
     * 每天凌晨一点同步
     */
    @Scheduled(cron = "0 0 1 * * ?")
//    @Scheduled(fixedDelay = 60000)
    public void userDictSync() {
        Long start = System.currentTimeMillis();
        log.info("同步人员字典信息定时任务执行：" + DateUtil8.getNowTime_EN());
        syncUserDict.execute();
        log.info("同步人员字典信息定时任务结束：" + DateUtil8.getNowTime_EN() + "耗时：" + (System.currentTimeMillis() - start));
    }
}
