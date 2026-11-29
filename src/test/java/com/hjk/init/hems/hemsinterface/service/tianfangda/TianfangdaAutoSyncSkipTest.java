package com.hjk.init.hems.hemsinterface.service.tianfangda;

import com.hjk.init.hems.hemsinterface.domain.bo.PatientInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatient;
import com.hjk.init.hems.hemsinterface.enums.PushReportStatusEnum;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocapatientMapper;
import com.hjk.init.hems.hemsinterface.service.tianfangda.impl.ExamDataServiceImpl;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.test.util.ReflectionTestUtils;
import tk.mybatis.mapper.entity.Config;
import tk.mybatis.mapper.mapperhelper.EntityHelper;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 天方达自动同步跳过规则：已生成/已推送报告不得因 MD5 或 isState 回落被删建重录。
 */
@RunWith(MockitoJUnitRunner.Silent.class)
public class TianfangdaAutoSyncSkipTest {

    @Mock
    private VocapatientMapper vocapatientMapper;

    private ExamDataServiceImpl examDataService;

    @Before
    public void setUp() {
        EntityHelper.initEntityNameMap(VocaPatient.class, new Config());
        examDataService = new ExamDataServiceImpl();
        ReflectionTestUtils.setField(examDataService, "vocapatientMapper", vocapatientMapper);
        // resetPatientConclusionInfo 在 count!=1 时不会删库，单测只验证是否进入重录分支
        when(vocapatientMapper.selectCountByExample(any())).thenReturn(0);
    }

    @Test
    public void shouldSkipAutoSync_whenCanPushReportGenerated() {
        VocaPatient patient = buildPatient(PushReportStatusEnum.CAN_PUSH.getStatus(), "5", 0);
        assertTrue(invokeShouldSkipAutoSync(patient));
        assertFalse(invokeNeedReImport(patient, "new-md5"));
        verify(vocapatientMapper, never()).updateByPrimaryKeySelective(any());
    }

    @Test
    public void shouldSkipAutoSync_whenCanPushReportPushed() {
        VocaPatient patient = buildPatient(PushReportStatusEnum.PUSHED.getStatus(), "5", 0);
        assertTrue(invokeShouldSkipAutoSync(patient));
        assertFalse(invokeNeedReImport(patient, "new-md5"));
    }

    @Test
    public void shouldSkipAutoSync_whenHlzjGenerateFailedState() {
        VocaPatient patient = buildPatient(6, "0", 0);
        assertTrue(invokeShouldSkipAutoSync(patient));
        assertFalse(invokeNeedReImport(patient, "new-md5"));
    }

    @Test
    public void shouldSkipAutoSync_whenQueuedOrRunning() {
        assertTrue(invokeShouldSkipAutoSync(buildPatient(1, "5", 0)));
        assertTrue(invokeShouldSkipAutoSync(buildPatient(2, "5", 1)));
    }

    @Test
    public void needReImport_whenInitAndMd5Changed_shouldReimport() {
        VocaPatient patient = buildPatient(PushReportStatusEnum.INIT.getStatus(), "5", 0);
        patient.setThirdReportMd5("old-md5");
        assertTrue(invokeNeedReImport(patient, "new-md5"));
    }

    @Test
    public void needReImport_whenInitAndStateBelowFive_shouldReimport() {
        VocaPatient patient = buildPatient(PushReportStatusEnum.INIT.getStatus(), "0", 0);
        patient.setThirdReportMd5("same-md5");
        assertTrue(invokeNeedReImport(patient, "same-md5"));
    }

    private VocaPatient buildPatient(Integer canPushReport, String isState, Integer isRunning) {
        VocaPatient patient = new VocaPatient();
        patient.setPatientCode("2610235107");
        patient.setCanPushReport(canPushReport);
        patient.setIsState(isState);
        patient.setIsRunning(isRunning);
        patient.setThirdReportMd5("old-md5");
        return patient;
    }

    private boolean invokeShouldSkipAutoSync(VocaPatient patient) {
        return Boolean.TRUE.equals(ReflectionTestUtils.invokeMethod(
                examDataService, "shouldSkipAutoSync", patient));
    }

    private boolean invokeNeedReImport(VocaPatient patient, String newMd5) {
        PatientInfoRequest request = new PatientInfoRequest();
        request.setPatientCode(patient.getPatientCode());
        request.setThirdReportMd5(newMd5);
        return Boolean.TRUE.equals(ReflectionTestUtils.invokeMethod(
                examDataService, "needReImport", patient, request));
    }
}
