package com.hjk.init.hems.hemsinterface.exceptions;

import lombok.Getter;

/** HJK 接口业务异常，由控制器统一转换为 HjkResponse。 */
@Getter
public class HjkException extends RuntimeException {

    private int status = 500;
    private String code = "HJK_ERROR";

    public HjkException(int status, String code, String message) {
        this(status, code, message, null);
    }

    public HjkException(int status, String code, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
        this.code = code;
    }

    public HjkException(String message) {
        this( message,null);
    }

    public HjkException( String message, Throwable cause) {
        super(message, cause);
    }
}
