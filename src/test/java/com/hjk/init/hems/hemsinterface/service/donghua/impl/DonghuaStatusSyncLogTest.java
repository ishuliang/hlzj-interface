package com.hjk.init.hems.hemsinterface.service.donghua.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.hjk.init.hems.hemsinterface.domain.tr.SysInterfaceLog;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatient;
import com.hjk.init.hems.hemsinterface.service.SysInterfaceLogService;
import com.hjk.init.hems.hemsinterface.service.donghua.DonghuaWebServiceClient;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 定时任务同步东华状态：更新动作写 sys_interface_log 的字段与内容校验。
 * 规则：interface_name=updateVocaPatientStatus，interface_desc=中文业务描述，
 * send_param=字段级「旧值/新值/是否变化」，req_param=触发原因+变更字段+更新后快照。
 */
public class DonghuaStatusSyncLogTest {

    @Test
    public void shouldWriteUpdateDetailIntoInterfaceLog() throws Exception {
        ExamDataServiceImpl service = new ExamDataServiceImpl();
        SysInterfaceLogService logService = Mockito.mock(SysInterfaceLogService.class);
        DonghuaWebServiceClient client = Mockito.mock(DonghuaWebServiceClient.class);
        Mockito.when(client.serviceUrl()).thenReturn("http://127.0.0.1/csp/hsb/DHC.Published.PUB0132.BS.PUB0132.cls");
        setField(service, "sysInterfaceLogService", logService);
        setField(service, "donghuaWebServiceClient", client);

        VocaPatient patient = new VocaPatient();
        patient.setIdPatient(1001);
        patient.setPatientCode("1100096467");
        patient.setCanPushReport(0);
        patient.setIsState("6");
        patient.setFinalExamName("梁汝冰");
        patient.setFinalExamTime("2026-01-01 00:00:00");
        patient.setIdFinalExam(12);

        Map<String, Object> before = new LinkedHashMap<>();
        before.put("主检医生姓名(finalExamName)", "");
        before.put("体检状态(isState)", "5");
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("主检医生姓名(finalExamName)", "梁汝冰");
        after.put("体检状态(isState)", "6");

        invokeInsertLog(service, patient, "同步东华状态：RP001返回初审医生(summaryDoctor=梁汝冰)，本地状态5→6(已主检)", before, after);

        ArgumentCaptor<SysInterfaceLog> captor = ArgumentCaptor.forClass(SysInterfaceLog.class);
        Mockito.verify(logService).insertLogEntity(captor.capture());
        SysInterfaceLog log = captor.getValue();

        Assert.assertEquals("interface_name 应为任务方法名", "updateVocaPatientStatus", log.getInterfaceName());
        Assert.assertEquals("interface_desc 应为中文业务描述", "定时任务同步东华状态-更新体检人信息(RP001)", log.getInterfaceDesc());
        Assert.assertEquals("1100096467", log.getPatientCode());
        Assert.assertEquals(Integer.valueOf(1001), log.getIdPatient());
        Assert.assertEquals("third_url 应为 RP001 服务地址",
                "http://127.0.0.1/csp/hsb/DHC.Published.PUB0132.BS.PUB0132.cls", log.getThirdUrl());
        Assert.assertEquals(Integer.valueOf(1), log.getIsState());
        Assert.assertNotNull(log.getCreateTime());
        Assert.assertNotNull(log.getEndTime());
        Assert.assertTrue("note 应记录触发原因", log.getNote().contains("summaryDoctor=梁汝冰"));

        JSONObject compare = JSON.parseObject(log.getSendParam());
        JSONObject stateDiff = compare.getJSONObject("体检状态(isState)");
        Assert.assertEquals("5", stateDiff.getString("旧值"));
        Assert.assertEquals("6", stateDiff.getString("新值"));
        Assert.assertTrue(stateDiff.getBooleanValue("是否变化"));
        JSONObject nameDiff = compare.getJSONObject("主检医生姓名(finalExamName)");
        Assert.assertTrue(nameDiff.getBooleanValue("是否变化"));

        JSONObject detail = JSON.parseObject(log.getReqParam());
        Assert.assertTrue(detail.getString("触发原因").contains("本地状态5→6(已主检)"));
        Assert.assertTrue("变更字段应包含状态与主检医生", detail.getJSONArray("变更字段").toString().contains("isState"));
        Assert.assertEquals(Integer.valueOf(0), detail.getInteger("当时canPushReport值"));
        Assert.assertNotNull(detail.getJSONObject("更新后字段"));
    }

    /** 字段无变化时（例如重复同步）变更字段应为「无」 */
    @Test
    public void shouldMarkNoChangedFieldWhenIdentical() throws Exception {
        ExamDataServiceImpl service = new ExamDataServiceImpl();
        SysInterfaceLogService logService = Mockito.mock(SysInterfaceLogService.class);
        DonghuaWebServiceClient client = Mockito.mock(DonghuaWebServiceClient.class);
        Mockito.when(client.serviceUrl()).thenReturn("http://127.0.0.1/x.cls");
        setField(service, "sysInterfaceLogService", logService);
        setField(service, "donghuaWebServiceClient", client);

        VocaPatient patient = new VocaPatient();
        patient.setPatientCode("1100096468");
        Map<String, Object> same = new LinkedHashMap<>();
        same.put("体检状态(isState)", "8");
        invokeInsertLog(service, patient, "重复同步", same, new LinkedHashMap<>(same));

        ArgumentCaptor<SysInterfaceLog> captor = ArgumentCaptor.forClass(SysInterfaceLog.class);
        Mockito.verify(logService).insertLogEntity(captor.capture());
        JSONObject detail = JSON.parseObject(captor.getValue().getReqParam());
        Assert.assertEquals("无（与库中值一致）", detail.get("变更字段"));
    }

    private static void invokeInsertLog(ExamDataServiceImpl service, VocaPatient patient, String reason,
                                        Map<String, Object> before, Map<String, Object> after) throws Exception {
        Method m = ExamDataServiceImpl.class.getDeclaredMethod("insertStatusSyncUpdateLog",
                VocaPatient.class, String.class, String.class, String.class, Map.class, Map.class);
        m.setAccessible(true);
        m.invoke(service, patient, "updateVocaPatientStatus", "定时任务同步东华状态-更新体检人信息(RP001)",
                reason, before, after);
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
