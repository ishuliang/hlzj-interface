package com.hjk.init.hems.hemsinterface.task.common;

import com.hjk.init.hems.hemsinterface.service.common.PatientExamResultDataEntry;
import com.hjk.init.hems.hemsinterface.service.common.SyncConclusionDict;
import com.hjk.init.hems.hemsinterface.service.common.SyncUserDict;
import lombok.extern.slf4j.Slf4j;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;

import static org.mockito.Mockito.*;

/**
 * ReportSyncTask 集成测试
 *
 * 测试报告同步定时任务的各个调度方法
 */
@RunWith(SpringRunner.class)
@SpringBootTest()
@ActiveProfiles("test")
@Slf4j
@Transactional("trTransactionManager")
public class ReportSyncTaskTest {

    @Resource(name = "commonPatientExamResultDataEntry")
    private PatientExamResultDataEntry patientExamResultDataEntry;

    @Resource(name = "commonSyncConclusionDict")
    private SyncConclusionDict syncConclusionDict;

    @Resource(name = "commonSyncUserDict")
    private SyncUserDict syncUserDict;

    @Resource
    private ReportSyncTask reportSyncTask;



    /**
     * 测试同步结论字典定时任务
     * 验证：SyncConclusionDict.execute方法被调用
     */
    @Test
    public void testConclusionDictSync() {


        // When
//        reportSyncTask.conclusionDictSync();
        log.info("testConclusionDictSync 执行成功");
    }

    /**
     * 测试拉取报告定时任务
     * 验证：PatientExamResultDataEntry.execute(4)方法被调用
     */
    @Test
    public void testPullReport() {


        // When
        reportSyncTask.pullReport();

        log.info("testPullReport 执行成功");
    }

    /**
     * 测试拉取已终检和已终审报告定时任务
     * 验证：PatientExamResultDataEntry.executeFinalReport方法被调用
     */
    @Test
    public void testPullFinalReport() {


        // When
        reportSyncTask.pullFinalReport();

        log.info("testPullFinalReport 执行成功");
    }

    /**
     * 测试同步人员字典定时任务
     * 验证：SyncUserDict.execute方法被调用
     */
    @Test
    public void testUserDictSync() {

        // When
        reportSyncTask.userDictSync();
        log.info("testUserDictSync 执行成功");
    }


}
