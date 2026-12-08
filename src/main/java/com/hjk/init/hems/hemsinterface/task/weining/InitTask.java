package com.hjk.init.hems.hemsinterface.task.weining;

import com.hjk.init.hems.hemsinterface.service.weining.ExamDataService;
import lombok.extern.slf4j.Slf4j;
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
@ConditionalOnExpression("'${hospital.name:}' == 'weining' and '${hospital.CalendarTask:0}' == '1'")

public class InitTask {
    @Resource(name = "syncCalendarExamDataTaskThreadPool")
    private ThreadPoolTaskExecutor syncCalendarExamDataTaskThreadPool;
    @Resource(name = "weiningExamDataService")
    private ExamDataService examDataService;

    @PostConstruct
    public void init(){
        syncCalendarExamDataTaskThreadPool.submit(()->examDataService.pullHistoryReport());
    }
}
