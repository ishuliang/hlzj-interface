package com.hjk.init.hems.hemsinterface.task.zhongke;

import com.hjk.init.hems.hemsinterface.service.zhongke.ExamDataService;
import cn.hutool.core.util.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;

/**
 * @author zlp
 * @description
 * @since 2026/6/11
 */
@Slf4j
@Component("InitTask")
@ConditionalOnExpression("'${hospital.name:}' == 'zhongke' and '${hospital.CalendarTask:0}' == '1'")
public class InitTask {
    @Resource(name = "syncCalendarExamDataTaskThreadPool")
    private ThreadPoolTaskExecutor syncCalendarExamDataTaskThreadPool;
    @Resource(name = "zhongkeExamDataService")
    private ExamDataService examDataService;

    /**
     * 是否执行历年分科数据更新任务：0-不执行，1-执行（默认不执行）
     */
    @Value("${hospital.CalendarUpdateTask:0}")
    private String calendarUpdateTask;

    @PostConstruct
    public void init(){
        syncCalendarExamDataTaskThreadPool.submit(()->examDataService.pullHistoryReport());
        updateCalendarDepartData();
    }

    /**
     * 提交历年分科数据更新任务，由 hospital.CalendarUpdateTask 开关单独控制。
     * 历年数据线程池为单线程（core=1/max=1），该任务会排在历年同步任务之后串行执行。
     */
    public void updateCalendarDepartData(){
        if (!StrUtil.equals(calendarUpdateTask, "1")) {
            log.info("历年分科数据更新任务未开启（hospital.CalendarUpdateTask={}），跳过", calendarUpdateTask);
            return;
        }
        log.info("历年分科数据更新任务已开启，提交执行");
        syncCalendarExamDataTaskThreadPool.submit(()->examDataService.updateCalendarDepartData());
    }
}
