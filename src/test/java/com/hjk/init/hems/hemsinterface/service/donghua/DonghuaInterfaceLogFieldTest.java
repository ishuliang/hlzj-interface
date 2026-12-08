package com.hjk.init.hems.hemsinterface.service.donghua;

import com.hjk.init.hems.hemsinterface.domain.bo.donghua.DonghuaApiProperties;
import com.hjk.init.hems.hemsinterface.domain.tr.SysInterfaceLog;
import com.hjk.init.hems.hemsinterface.service.SysInterfaceLogService;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

/**
 * sys_interface_log 字段约定单元测试（东华 RequestSubmitNew）：
 * interface_name = 调用方法名 RequestSubmitNew；interface_desc = 中文业务描述（如「东华 查询分科结果(RP001)」）
 */
public class DonghuaInterfaceLogFieldTest {

    /** RequestCode → interface_desc 中文文案 */
    @Test
    public void shouldDescribeRequestCodeInChinese() {
        Assert.assertEquals("东华 查询分科结果(RP001)", DonghuaWebServiceClient.describeRequestCode("RP001"));
        Assert.assertEquals("东华 查询站点列表(RP002)", DonghuaWebServiceClient.describeRequestCode("RP002"));
        Assert.assertEquals("东华 查询结论建议级别(RP003)", DonghuaWebServiceClient.describeRequestCode("RP003"));
        Assert.assertEquals("东华 查询结论建议库(RP004)", DonghuaWebServiceClient.describeRequestCode("RP004"));
        Assert.assertEquals("东华 回传总检结果(RP005)", DonghuaWebServiceClient.describeRequestCode("RP005"));
        Assert.assertEquals("东华 状态变更(RP006)", DonghuaWebServiceClient.describeRequestCode("RP006"));
        Assert.assertEquals("东华 查询总检记录(RP007)", DonghuaWebServiceClient.describeRequestCode("RP007"));
        // 未知业务码：保留原始码便于排查
        Assert.assertEquals("东华 RP999", DonghuaWebServiceClient.describeRequestCode("RP999"));
        Assert.assertEquals("东华 未知业务码", DonghuaWebServiceClient.describeRequestCode(""));
        Assert.assertEquals("东华 未知业务码", DonghuaWebServiceClient.describeRequestCode(null));
    }

    /**
     * 调用 RequestSubmitNew 时（此处 URL 指向不可达地址，走异常分支，但日志插入已发生），
     * 断言写入日志表的 interface_name / interface_desc / third_url / send_param
     */
    @Test
    public void shouldWriteMethodNameAndChineseDescIntoLog() throws Exception {
        DonghuaWebServiceClient client = new DonghuaWebServiceClient();

        DonghuaApiProperties properties = new DonghuaApiProperties();
        setField(properties, "wsUrl", "http://127.0.0.1:1/csp/hsb/DHC.Published.PUB0132.BS.PUB0132.cls");
        SysInterfaceLogService logService = Mockito.mock(SysInterfaceLogService.class);
        Mockito.when(logService.insertLog(Mockito.anyString(), Mockito.anyString(), Mockito.anyString()))
                .thenReturn(new SysInterfaceLog());

        setField(client, "donghuaApiProperties", properties);
        setField(client, "sysInterfaceLogService", logService);

        Map<String, Object> param = new HashMap<>();
        param.put("HPNo", "1100096467");
        client.requestSubmitNewRaw("RP001", param);

        ArgumentCaptor<String> urlCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> descCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> paramCaptor = ArgumentCaptor.forClass(String.class);
        Mockito.verify(logService).insertLog(urlCaptor.capture(), descCaptor.capture(), paramCaptor.capture());

        Assert.assertEquals("interface_desc 应为中文业务描述", "东华 查询分科结果(RP001)", descCaptor.getValue());
        Assert.assertEquals("url 应为 WebService 地址",
                "http://127.0.0.1:1/csp/hsb/DHC.Published.PUB0132.BS.PUB0132.cls", urlCaptor.getValue());
        Assert.assertTrue("send_param 应为 RequestParam JSON", paramCaptor.getValue().contains("1100096467"));

        // interface_name 在插入后被 set 到实体，由 finally 的 updateLog 落库
        ArgumentCaptor<SysInterfaceLog> logCaptor = ArgumentCaptor.forClass(SysInterfaceLog.class);
        Mockito.verify(logService).updateLog(logCaptor.capture());
        Assert.assertEquals("interface_name 应为调用方法名", "RequestSubmitNew", logCaptor.getValue().getInterfaceName());
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
