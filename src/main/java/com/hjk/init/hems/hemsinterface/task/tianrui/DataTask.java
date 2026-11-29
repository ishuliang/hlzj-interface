package com.hjk.init.hems.hemsinterface.task.tianrui;

import com.hjk.init.hems.hemsinterface.service.tianrui.DictUserService;
import com.hjk.init.hems.hemsinterface.service.tianrui.ExamDataService;
import com.hjk.init.hems.hemsinterface.service.tianrui.HmYwJkwjjgService;
import lombok.extern.slf4j.Slf4j;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

@Slf4j
@Component
@Configuration
@EnableScheduling
@EnableAsync
@ConditionalOnProperty(name = "hospital.name",havingValue = "tianrui")
public class DataTask {

    @Resource
    private HmYwJkwjjgService hmYwJkwjjgService;

    @Resource
    private DictUserService dictUserService;

    @Resource
    private ExamDataService examDataService;

    @Resource(name = "syncCalendarExamDataTaskThreadPool")
    private ThreadPoolTaskExecutor syncCalendarExamDataTaskThreadPool;
    private final Object syncReportLock = new Object();
    private volatile boolean isSyncReportRunning = false;

    /**
     * 每天早上5点、中午11点、晚10点进行数据获取
     */
    //@Scheduled(cron = "0 0 5,13,22 * * ? ")
    public void task() {
        log.info("同步问卷开始");
        hmYwJkwjjgService.excuteSync();
        log.info("同步问卷结束");
    }

    /**
     * 每天晚23点进行数据获取
     */
    @Scheduled(cron = "0 0 23 * * ? ")
    public void userDataTask() {
        log.info("定时同步人员信息开始");
        dictUserService.thirdPartyUserDataSync();
        log.info("定时同步人员信结束");
    }

    /**
     * 每天凌晨四点进行科室数据同步
     */
    @Scheduled(cron = "0 0 4 * * ? ")
    public void syncCalendarExamData() {
        log.info("同步科室数据任务启动");
        examDataService.syncDepartData();
        log.info("同步科室数据任务结束");
    }

    /**
     * 每天凌晨五点进行字典结论数据同步
     */
    @Scheduled(cron = "0 0 5 * * ? ")
    public void syncDictConclusion() {
        log.info("同步字典结论数据任务启动");
        examDataService.syncDictConclusionData();
        log.info("同步字典结论数据任务结束");
    }

    /**
     * 每五分钟进行报告数据同步
     */
    @Scheduled(fixedDelay = 60000)
    public void syncReport() {
        if (isSyncReportRunning) {
            log.info("⏸️ 任务正在执行中，跳过本次调度");
            return;
        }
        synchronized (syncReportLock) {
            log.info("🚀 同步报告数据任务启动 - 线程: {}", Thread.currentThread().getName());
            try {
                isSyncReportRunning = true;
                examDataService.syncNotImportPatients(-15,-1);
                // 同步问卷数据
                hmYwJkwjjgService.excuteSync();
                log.info("✅ 同步报告数据任务执行完成");
            } catch (Exception e) {
                log.error("❌ 任务执行异常", e);
            } finally {
                isSyncReportRunning = false;
            }
        }
    }

    /**
     * 同步最近三天的体检人影像图片数据
     */
    //@Scheduled(cron = "0 0 1 * * ? ")
    public void syncImage() {
        log.info("同步影像数据任务启动");
        examDataService.syncImage();
        log.info("同步影像数据任务结束");
    }

    /**
     * 每分钟同步报告分配信息
     */
    @Scheduled(fixedDelay = 60000)
    public void morningAssignInfoSyncTask() {
        log.info("同步报告分配信息任务开始");
        examDataService.syncAssignDoctorInfoTask();
        log.info("同步报告分配信息任务结束");
    }

    /**
     * 每隔60分钟同步报告状态数据
     */
    @Scheduled(cron = "0 0 0/1 * * ?")
    public void syncReportStatus() {
        log.info("同步报告状态任务开始");
        examDataService.syncReportStatusTask(15);
        log.info("同步报告状态任务结束");
    }

    /**
     * 每天7点~18点之间每隔10分钟同步报告状态数据
     */
    @Scheduled(cron = "0 0/15 7-18 * * ?")
    public void syncRejectStatus(){
        log.info("同步报告打回状态任务开始");
        examDataService.syncRejectStatus(20);
        log.info("同步报告打回状态任务结束");
    }



}
