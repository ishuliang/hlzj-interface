package com.hjk.init.hems.hemsinterface.task.tianfangda;

import com.hjk.init.hems.hemsinterface.domain.bo.ApiResponse;
import com.hjk.init.hems.hemsinterface.service.tianfangda.QcDataService;
import com.hjk.init.hems.hemsinterface.util.DateUtil8;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * 天方达质控待办同步定时任务
 * <p>
 * 轮询读取近20天「分科开始时间」范围内【质控】未完成的分科数据，按 体检号+科室 计算MD5：
 * MD5 无变化不处理；有变化则先删旧数据、写入中间表 tianfangdaQcData 并推送主检服务。
 *
 * @author zlp
 * @since 2026/2/28
 */
@Slf4j
@Component
@Configuration
@EnableScheduling
@EnableAsync
@ConditionalOnExpression("'${hospital.name:}' == 'tianfangda' and '${hospital.taskenable:0}' == '1'")
public class QcDataSyncTask {

    /** 统计近N天（按【分科开始时间】） */
    private static final int QC_DAYS = 20;

    @Resource(name = "tianfangdaQcDataService")
    private QcDataService qcDataService;

    /**
     * 质控待办同步：每30分钟执行一次
     */
    @Scheduled(cron = "0 0/30 * * * ?")
    public void syncQcPendingDepartData() {
        long start = System.currentTimeMillis();
        log.info("质控待办同步定时任务执行：{}", DateUtil8.getNowTime_EN());
        try {
            ApiResponse response = qcDataService.syncQcPendingDepartData(QC_DAYS);
            log.info("质控待办同步定时任务完成：{}，耗时{}ms", response.getMessage(), System.currentTimeMillis() - start);
        } catch (Exception e) {
            log.error("质控待办同步定时任务异常", e);
        }
    }
}
