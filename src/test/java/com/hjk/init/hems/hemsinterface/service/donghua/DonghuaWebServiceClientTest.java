package com.hjk.init.hems.hemsinterface.service.donghua;

import com.alibaba.fastjson.JSON;
import com.hjk.init.hems.hemsinterface.domain.bo.donghua.RequestSubmitNewResult;
import org.junit.Assert;
import org.junit.Test;

/**
 * DonghuaWebServiceClient 单元测试：
 * 校验 SOAP 应答中 RequestSubmitNewResult 的 CDATA 剥离，以及 ResultCode（字符串"0"/数字0）兼容
 */
public class DonghuaWebServiceClientTest {

    private final DonghuaWebServiceClient client = new DonghuaWebServiceClient();

    /** 现场 RP001 应答形态：CDATA 包裹 + ResultCode 为字符串 "0" */
    @Test
    public void shouldStripCdataAndTreatStringZeroAsSuccess() {
        String soap = "<SOAP-ENV:Envelope xmlns:SOAP-ENV=\"http://schemas.xmlsoap.org/soap/envelope/\"><SOAP-ENV:Body>"
                + "<RequestSubmitNewResponse xmlns=\"http://www.dhcc.com.cn\">"
                + "<RequestSubmitNewResult><![CDATA[{\"ResultCode\":\"0\",\"ResultDesc\":\"成功\","
                + "\"ResultList\":{\"HPNo\":\"1100096467\",\"name\":\"谢允军\"}}]]>"
                + "</RequestSubmitNewResult></RequestSubmitNewResponse></SOAP-ENV:Body></SOAP-ENV:Envelope>";

        String json = client.extractRequestSubmitNewResult(soap);
        Assert.assertNotNull(json);
        Assert.assertTrue("应剥离 CDATA 外壳", json.startsWith("{") && json.endsWith("}"));

        RequestSubmitNewResult result = JSON.parseObject(json, RequestSubmitNewResult.class);
        Assert.assertEquals("0", result.getResultCode());
        Assert.assertTrue("字符串 0 视为成功", result.isSuccess());
    }

    /** 带命名空间前缀 + ResultCode 为数字 0（现场 RP007 形态） */
    @Test
    public void shouldSupportNumericResultCodeAndNamespacePrefix() {
        String soap = "<s0:RequestSubmitNewResult xmlns:s0=\"http://www.dhcc.com.cn\"><![CDATA[{\"ResultCode\":0,\"ResultDesc\":\"成功\",\"ResultList\":[]}]]></s0:RequestSubmitNewResult>";
        String json = client.extractRequestSubmitNewResult(soap);
        RequestSubmitNewResult result = JSON.parseObject(json, RequestSubmitNewResult.class);
        Assert.assertTrue("数字 0 视为成功", result.isSuccess());
    }

    @Test
    public void shouldReturnNullWhenNoResultElementOrBlank() {
        Assert.assertNull(client.extractRequestSubmitNewResult("<html>soap fault</html>"));
        Assert.assertNull(client.extractRequestSubmitNewResult(""));
        Assert.assertNull(client.extractRequestSubmitNewResult(null));
    }
}
