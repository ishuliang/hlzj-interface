package com.hjk.init.hems.hemsinterface.exceptions;

/** 体软返回了有效响应，但业务处理失败。 */
public class KangpingBusinessFailure extends RuntimeException {
    public KangpingBusinessFailure(String message) {
        super(message);
    }
}
