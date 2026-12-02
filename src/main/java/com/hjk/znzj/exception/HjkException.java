package com.hjk.znzj.exception;

import lombok.Getter;

/** HJK 接口业务异常，由控制器统一转换为 HjkResponse。 */
@Getter
public class HjkException extends RuntimeException {

    public HjkException(String message) {
        this( message,null);
    }

    public HjkException( String message, Throwable cause) {
        super(message, cause);
    }
}
