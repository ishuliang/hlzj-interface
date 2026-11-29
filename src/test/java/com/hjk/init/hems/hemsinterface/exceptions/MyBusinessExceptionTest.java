package com.hjk.init.hems.hemsinterface.exceptions;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * 业务异常必须把原因落到 Throwable.message。
 *
 * <p>修复前构造函数未调用 super(msg)，日志只会打印 "MyBusinessException: null"，
 * 导致绵阳报告同步中断的真实原因无法从日志辨认。</p>
 */
public class MyBusinessExceptionTest {

    @Test
    public void messageShouldBeCarriedToThrowable() {
        MyBusinessException exception = new MyBusinessException(-1, "体检人年龄不能为空");
        assertEquals("体检人年龄不能为空", exception.getMessage());
        assertEquals("体检人年龄不能为空", exception.getMsg());
        assertEquals(Integer.valueOf(-1), exception.getCode());
    }

    @Test
    public void nullMessageShouldStayNull() {
        // ResultStatusCode 目前是空枚举，异常 message 可能为空，此时不应伪造文案
        MyBusinessException exception = new MyBusinessException(-1, null);
        assertNull(exception.getMessage());
        assertEquals(Integer.valueOf(-1), exception.getCode());
    }
}
