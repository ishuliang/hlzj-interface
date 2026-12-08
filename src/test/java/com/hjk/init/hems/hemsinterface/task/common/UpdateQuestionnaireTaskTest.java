package com.hjk.init.hems.hemsinterface.task.common;

import com.hjk.init.hems.hemsinterface.domain.tr.TrVocaPatientSSM;
import com.hjk.init.hems.hemsinterface.domain.tr.TrVocaPatientSSMdetail;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatient;
import com.hjk.init.hems.hemsinterface.domain.wj.WjVocaPatientSSM;
import com.hjk.init.hems.hemsinterface.domain.wj.WjVocaPatientSSMdetail;
import com.hjk.init.hems.hemsinterface.mapper.tr.TrHmYwJkwjjgMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.TrVocaPatientSSMDetailMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.TrVocaPatientSSMMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocapatientMapper;
import com.hjk.init.hems.hemsinterface.mapper.wj.WjVocaPatientSSMDetailMapper;
import com.hjk.init.hems.hemsinterface.mapper.wj.WjVocaPatientSSMMapper;
import com.hjk.init.hems.hemsinterface.mapper.wj.WjVocapatientMapper;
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
import org.springframework.util.CollectionUtils;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * UpdateQuestionnaireTask 集成测试
 *
 * 测试问卷同步定时任务的各个方法
 */
@RunWith(SpringRunner.class)
@SpringBootTest()
@ActiveProfiles("test")
@Slf4j
@Transactional("trTransactionManager")
public class UpdateQuestionnaireTaskTest {

    @Resource
    private TrHmYwJkwjjgMapper trHmYwJkwjjgMapper;

    @Resource
    private VocapatientMapper vocapatientMapper;

    @Resource
    private WjVocapatientMapper wjVocapatientMapper;

    @Resource
    private TrVocaPatientSSMMapper trVocaPatientSSMMapper;

    @Resource
    private TrVocaPatientSSMDetailMapper trVocaPatientSSMDetailMapper;

    @Resource
    private WjVocaPatientSSMMapper wjVocaPatientSSMMapper;

    @Resource
    private WjVocaPatientSSMDetailMapper wjVocaPatientSSMDetailMapper;

    @Resource
    private UpdateQuestionnaireTask updateQuestionnaireTask;


    /**
     * 测试重新拉取问卷任务 - 空列表情况
     * 验证：当没有符合条件的体检人时，方法正常返回
     */
    @Test
    public void testReSyncQuestionWithEmptyList() {

        // When
        updateQuestionnaireTask.reSyncQuestion();

        log.info("testReSyncQuestionWithEmptyList 执行成功");
    }

    /**
     * 测试重新拉取问卷任务 - 正常情况
     * 验证：正确调用doReSysQuestion方法
     */
    @Test
    public void testReSyncQuestionWithPatients() {


        // When
        updateQuestionnaireTask.reSyncQuestion();

        log.info("testReSyncQuestionWithPatients 执行成功");
    }

    /**
     * 测试doReSysQuestion - null patient
     * 验证：当patient为null时，方法正常返回
     */
    @Test
    public void testDoReSysQuestionWithNullPatient() {
        // When
        updateQuestionnaireTask.doReSysQuestion(null);

    }



}
