package com.hjk.init.hems.hemsinterface.task.weining;

import lombok.extern.slf4j.Slf4j;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;

/**
 * ReportSyncTask 集成测试
 *
 * 测试报告同步定时任务的各个调度方法
 */
@RunWith(SpringRunner.class)
@SpringBootTest(properties = {
        "hospital.name=weining",
        "hospital.taskenable=1"
})
@ActiveProfiles("weining")
@Slf4j
@Transactional("trTransactionManager")
public class ReportSyncTaskTest {

    @Resource
    private SyncDataTask syncDataTask;


    /**
     * 测试拉取报告定时任务
     */
    @Test
    public void testPullReport() {
        syncDataTask.pullReport();
    }
}
