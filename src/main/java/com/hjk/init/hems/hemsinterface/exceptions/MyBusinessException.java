package com.hjk.init.hems.hemsinterface.exceptions;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;

/**
 * @version V1.0
 * @Title:
 * @ClassName: com.hjk.init.hems.exceptions.MyBusinessException.java
 * @Description:
 * @Copyright 禾连健康 - Powered By 项目实施部
 * @author: J.X.H.
 * @date: 2020-04-09 15:22
 */

@Data
@Slf4j
public class MyBusinessException extends RuntimeException {

    private Integer code;

    private String msg;

    public MyBusinessException(ResultStatusCode resultStatusCode) {
        // message 必须落到 Throwable，否则日志只会打印 "MyBusinessException: null"，无法定位原因
        super(resultStatusCode.getMsg());
        this.code = resultStatusCode.getCode();
        this.msg = resultStatusCode.getMsg();
    }

    public MyBusinessException(Integer code, String msg) {
        super(msg);
        this.code = code;
        this.msg = msg;
    }

    public MyBusinessException(ResultStatusCode resultStatusCode, String msg) {
        super(msg);
        this.code = resultStatusCode.getCode();
        this.msg = msg;
    }
}
