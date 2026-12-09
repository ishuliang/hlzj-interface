package com.hjk.init.hems.hemsinterface.exceptions;

/** 康平接口统一使用整数业务码的异常。 */
public class KangpingException extends RuntimeException {
    private final int status;
    private final int code;

    public KangpingException(int status, int code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public int getStatus() {
        return status;
    }

    public int getCode() {
        return code;
    }
}
