package com.hjk.init.hems.hemsinterface.task.common;

import com.hjk.init.hems.hemsinterface.service.common.PatientExamResultDataEntry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;

@Slf4j
@Component("CalendarTask")
@ConditionalOnExpression("'${hospital.name:}' == 'common' and '${hospital.CalendarTask:0}' == '1'")
public class CalendarTask {
    @Resource(name = "syncCalendarExamDataTaskThreadPool")
    private ThreadPoolTaskExecutor syncCalendarExamDataTaskThreadPool;

    @Resource(name = "commonPatientExamResultDataEntry")
    private PatientExamResultDataEntry patientExamResultDataEntry;


    @PostConstruct
    public void init(){
        syncCalendarExamDataTaskThreadPool.submit(()->patientExamResultDataEntry.pullHistoryReport());
    }
}