package com.hjk.init.hems.hemsinterface.service.donghua.impl;

import com.alibaba.fastjson.JSONObject;
import com.hjk.init.hems.hemsinterface.domain.bo.donghua.RequestSubmitNewResult;
import com.hjk.init.hems.hemsinterface.domain.tr.SysInterfaceLog;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatient;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocapatientMapper;
import com.hjk.init.hems.hemsinterface.service.SysInterfaceLogService;
import com.hjk.init.hems.hemsinterface.service.donghua.DonghuaWebServiceClient;
import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import tk.mybatis.mapper.entity.Config;
import tk.mybatis.mapper.mapperhelper.EntityHelper;
import tk.mybatis.mapper.entity.Example;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 定时任务同步东华打回状态：按 RP001 初审医生/审核医生两档回退 + 每次更新写 sys_interface_log。
 */
public class DonghuaRejectStatusSyncTest {

    @BeforeClass
    public static void initEntityMetadata() {
        Config config = new Config();
        EntityHelper.initEntityNameMap(VocaPatient.class, config);
        EntityHelper.initEntityNameMap(SysInterfaceLog.class, config);
    }

    /** 本地已主检(6)但 RP001 无初审医生 → 退回待初检(5)，并写日志 */
    @Test
    public void shouldRollbackToPendingInitialWhenSummaryDoctorMissing() throws Exception {
        VocaPatient patient = patient("1100000001", "6");
        List<SysInterfaceLog> logs = run(Arrays.asList(patient),
                rp001("", ""));
        Assert.assertEquals("本地状态应改为 5（待初检）", "5", patient.getIsState());
        Assert.assertEquals("应写一条日志", 1, logs.size());
        Assert.assertEquals("syncRejectStatus", logs.get(0).getInterfaceName());
        Assert.assertEquals("定时任务同步东华状态-打回回退体检人信息(RP001)", logs.get(0).getInterfaceDesc());
        Assert.assertTrue(logs.get(0).getNote().contains("summaryDoctor"));
    }

    /** 本地已终审(8)但 RP001 无审核医生 → 退回待终审(6) */
    @Test
    public void shouldRollbackToPendingFinalWhenAuditDoctorMissing() throws Exception {
        VocaPatient patient = patient("1100000002", "8");
        List<SysInterfaceLog> logs = run(Arrays.asList(patient), rp001("梁汝冰", ""));
        Assert.assertEquals("本地状态应改为 6（待终审）", "6", patient.getIsState());
        Assert.assertEquals(1, logs.size());
        Assert.assertTrue(logs.get(0).getNote().contains("auditDoctor"));
    }

    /** 三方医生都在 → 不回退、不写日志 */
    @Test
    public void shouldKeepStateWhenDoctorsPresent() throws Exception {
        VocaPatient patient = patient("1100000003", "8");
        List<SysInterfaceLog> logs = run(Arrays.asList(patient), rp001("梁汝冰", "陈华"));
        Assert.assertEquals("状态不应变化", "8", patient.getIsState());
        Assert.assertTrue("不应写日志", logs.isEmpty());
    }

    /** RP001 无应答 → 跳过，不改状态、不写日志 */
    @Test
    public void shouldSkipWhenRp001Failed() throws Exception {
        VocaPatient patient = patient("1100000004", "6");
        List<SysInterfaceLog> logs = run(Arrays.asList(patient), null);
        Assert.assertEquals("6", patient.getIsState());
        Assert.assertTrue(logs.isEmpty());
    }

    // ---------------- helpers ----------------

    private List<SysInterfaceLog> run(List<VocaPatient> patients, RequestSubmitNewResult rp001) throws Exception {
        ExamDataServiceImpl service = new ExamDataServiceImpl();
        VocapatientMapper patientMapper = Mockito.mock(VocapatientMapper.class);
        DonghuaWebServiceClient client = Mockito.mock(DonghuaWebServiceClient.class);
        SysInterfaceLogService logService = Mockito.mock(SysInterfaceLogService.class);

        Mockito.when(patientMapper.selectByExample(Mockito.any(Example.class)))
                .thenReturn(new ArrayList<>(patients));
        for (VocaPatient p : patients) {
            Mockito.when(patientMapper.selectByPrimaryKey(p.getIdPatient())).thenReturn(p);
        }
        Mockito.when(client.requestSubmitNewNotPrintResponseBody(Mockito.anyString(), Mockito.any()))
                .thenReturn(rp001);
        Mockito.when(client.serviceUrl()).thenReturn("http://127.0.0.1/x.cls");

        setField(service, "vocapatientMapper", patientMapper);
        setField(service, "donghuaWebServiceClient", client);
        setField(service, "sysInterfaceLogService", logService);

        service.syncRejectStatus(10);

        ArgumentCaptor<SysInterfaceLog> captor = ArgumentCaptor.forClass(SysInterfaceLog.class);
        Mockito.verify(logService, Mockito.atLeast(0)).insertLogEntity(captor.capture());
        return captor.getAllValues();
    }

    private static VocaPatient patient(String code, String isState) {
        VocaPatient p = new VocaPatient();
        p.setIdPatient(code.hashCode() & 0x7fffffff);
        p.setPatientCode(code);
        p.setIsState(isState);
        p.setDeleted(0);
        p.setCanPushReport(0);
        p.setFinalJudgmentTime("2026-01-02 00:00:00");
        p.setFinalJudgmentName("陈华");
        p.setFinalExamTime("2026-01-01 00:00:00");
        p.setFinalExamName("梁汝冰");
        return p;
    }

    private static RequestSubmitNewResult rp001(String summaryDoctor, String auditDoctor) {
        JSONObject data = new JSONObject();
        data.put("HPNo", "1100000001");
        data.put("summaryDoctor", summaryDoctor);
        data.put("summaryDate", "2026-01-01");
        data.put("auditDoctor", auditDoctor);
        data.put("auditDate", "2026-01-02");
        RequestSubmitNewResult r = new RequestSubmitNewResult();
        r.setResultCode("0");
        r.setResultDesc("成功");
        r.setResultList(data);
        return r;
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
