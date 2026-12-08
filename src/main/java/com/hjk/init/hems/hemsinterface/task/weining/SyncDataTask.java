package com.hjk.init.hems.hemsinterface.task.weining;

import cn.hutool.core.date.DateUtil;
import com.hjk.init.hems.hemsinterface.domain.tr.SysInterfaceLog;
import com.hjk.init.hems.hemsinterface.mapper.tr.SysInterfaceLogMapper;
import com.hjk.init.hems.hemsinterface.service.weining.*;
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
@ConditionalOnExpression("'${hospital.name:}' == 'weining' and '${hospital.taskenable:0}' == '1'")
public class SyncDataTask {

    @Resource(name = "weiningReportDataService")
    private ReportDataService reportDataService;
    @Resource(name = "weiningQuestionnaireDictService")
    private QuestionnaireDictService questionnaireDictService;
    @Resource(name = "weiningDictDataService")
    private DictDataService dictDataService;
    @Resource
    private SysInterfaceLogMapper sysInterfaceLogMapper;
    @Resource(name = "weiningExamDataService")
    private ExamDataService examDataService;


    /**
     * 每天凌晨3点同步结论
     */
//    @Scheduled(cron = "0 0 3 * * ?")
    public void conclusionSync() {
        log.info("同步结论字典信息定时任务执行：" + DateUtil8.getNowTime_EN());
        dictDataService.syncConclusionDict();
        log.info("同步结论字典信息定时任务执行完成：" + DateUtil8.getNowTime_EN());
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
    @Scheduled(cron = "0 0/15 7-20 * * *")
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
     * 每5分钟同步一次
     */
    // @Scheduled(cron = "0 0/5 * * * ?")
    @Scheduled(fixedDelay = 2 * 60000)
    public void pullReport() {
        long start = System.currentTimeMillis();
        log.info("拉取报告定时任务执行：" + DateUtil8.getNowTime_EN());
        Date startDate = DateUtil.offsetDay(new Date(), 0);
        // 0，未初审、已初审都能查到
        examDataService.syncPatientData(0,true,startDate,20);
        // examDataService.syncPatientData(1,true,startDate,20);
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
    }
}
