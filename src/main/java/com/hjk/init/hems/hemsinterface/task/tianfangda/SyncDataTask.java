package com.hjk.init.hems.hemsinterface.task.tianfangda;

import cn.hutool.core.date.DateUtil;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.ConclusionSyncResultDTO;
import com.hjk.init.hems.hemsinterface.domain.tr.SysInterfaceLog;
import com.hjk.init.hems.hemsinterface.domain.tr.TianfangdaQcData;
import com.hjk.init.hems.hemsinterface.mapper.tr.SysInterfaceLogMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.TianfangdaQcDataMapper;
import com.hjk.init.hems.hemsinterface.service.tianfangda.*;
import com.hjk.init.hems.hemsinterface.util.DateUtil8;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.Date;

/**
 * @author zlp
 * @description
 * @since 2025/5/15
 */
@Slf4j
@Component
@Configuration
@EnableScheduling
@EnableAsync
@ConditionalOnExpression("'${hospital.name:}' == 'tianfangda' and '${hospital.taskenable:0}' == '1'")
public class SyncDataTask {

    /**
     * 结论同步窗口：近N天（按视图【更新时间】比较）
     */
    private static final int CONCLUSION_SYNC_DAYS = 2;

    @Resource(name = "tianfangdaReportDataService")
    private ReportDataService reportDataService;
    @Resource(name = "tianfangdaQuestionnaireDictService")
    private QuestionnaireDictService questionnaireDictService;
    @Resource(name = "tianfangdaDictDataService")
    private DictDataService dictDataService;
    @Resource
    private SysInterfaceLogMapper sysInterfaceLogMapper;
    @Resource(name = "tianfangdaExamDataService")
    private ExamDataService examDataService;
    @Resource
    private TianfangdaQcDataMapper tianfangdaQcDataMapper;


    /**
     * 结论同步：每小时整点同步近两天变更的结论
     * <p>
     * 数据来源视图 futian_user.V_HL_AI_ZDJY，按【更新时间】比较，窗口 [now-2天, now]。
     */
    @Scheduled(cron = "0 0 * * * ?")
    public void conclusionSync() {
        long start = System.currentTimeMillis();
        log.info("同步结论字典信息定时任务执行：" + DateUtil8.getNowTime_EN());
        try {
            ConclusionSyncResultDTO result = dictDataService.syncConclusionDictRecentDays(CONCLUSION_SYNC_DAYS);
            log.info("同步结论字典信息定时任务执行完成：{}，耗时{}ms", result.summary(), System.currentTimeMillis() - start);
        } catch (Exception e) {
            log.error("同步结论字典信息定时任务异常", e);
        }
    }

    /**
     * 每天凌晨2点同步用户
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void userDictSync() {
        log.info("同步用户字典信息定时任务执行：" + DateUtil8.getNowTime_EN());
        dictDataService.syncUserDict();
        log.info("同步用户字典信息定时任务执行完成：" + DateUtil8.getNowTime_EN());
    }

    /**
     * 每天凌晨2点同步科室
     */
    // @Scheduled(cron = "0 0 2 * * ?")
    public void deptDictSync() {
        log.info("同步科室字典信息定时任务执行：" + DateUtil8.getNowTime_EN());
        dictDataService.deptDictSync();
        log.info("同步科室字典信息定时任务执行完成：" + DateUtil8.getNowTime_EN());
    }


    /**
     * 定时任务同步报告状态
     */
    @Scheduled(cron = "0 0/30 7-20 * * *")
    public void updateVocaPatientStatus() {
        long start = System.currentTimeMillis();
        log.info("定时任务更新报告状态执行......");
        examDataService.updateVocaPatientStatus(30);
        log.info("定时任务更新报告状态完成，耗时{}......", System.currentTimeMillis() - start);
    }

    /**
     * 同步报告打回状态
     */
    @Scheduled(cron = "0 0/20 7-20 * * *")
    public void syncRejectStatus() {
        long start = System.currentTimeMillis();
        log.info("同步报告打回状态任务开始......");
        examDataService.syncRejectStatus(30);
        log.info("同步报告打回状态任务完成，耗时{}......", System.currentTimeMillis() - start);
    }


    /**
     * 同步分配信息
     */
    // @Scheduled(cron = "0 0/15 * * * *")
    public void syncAssignDoctorInfoTask() {
        long start = System.currentTimeMillis();
        log.info("同步分配医生");
        examDataService.syncAssignDoctorInfoTask(20);
        log.info("同步分配医生任务完成，耗时{}......", System.currentTimeMillis() - start);
    }

    /**
     * 每2分钟同步一次
     */
    @Scheduled(fixedDelay = 2 * 60000)
    public void pullReport() {
        long start = System.currentTimeMillis();
        log.info("拉取报告定时任务执行：" + DateUtil8.getNowTime_EN());
        Date startDate = DateUtil.offsetDay(new Date(), 0);
        examDataService.syncPatientData(1,true,startDate,20);
        log.info("拉取报告定时任务执行完成，耗时{}......", System.currentTimeMillis() - start);
    }



    @Scheduled(cron = "0 10 1 * * ?") // 每天凌晨1点00分触发
    public void deleteOldLogsDatabase() {
        log.info("开始执行日志清理任务...");
        // 删除创建时间1个月前的数据
        Example example = new Example(SysInterfaceLog.class);
        example.createCriteria().andLessThanOrEqualTo("createTime", DateUtil.offsetMonth(new Date(), -1));
        sysInterfaceLogMapper.deleteByExample(example);
        log.info("日志清理任务执行完成...");

        // 质控中间表数据只保留两个月（OperateTime 为 yyyy-MM-dd HH:mm:ss 字符串，可直接比较）
        try {
            String expireTime = DateUtil.offsetMonth(new Date(), -2).toString("yyyy-MM-dd HH:mm:ss");
            Example qcExample = new Example(TianfangdaQcData.class);
            qcExample.createCriteria().andLessThanOrEqualTo("operateTime", expireTime);
            int deleted = tianfangdaQcDataMapper.deleteByExample(qcExample);
            log.info("质控中间表清理完成，过期时间：{}，删除{}条", expireTime, deleted);
        } catch (Exception e) {
            log.error("质控中间表清理异常", e);
        }
    }
}
