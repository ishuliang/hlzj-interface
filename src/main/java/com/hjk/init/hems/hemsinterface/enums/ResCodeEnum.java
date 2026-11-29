package com.hjk.init.hems.hemsinterface.enums;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName ResCodeEnum.java
 * @Description 返回状态码
 * @createTime 2024年08月07日 10:05:00
 */
public enum ResCodeEnum {


    /**
     * 成功
     */
    SUCCESS(200),

    /**
     * 失败
     */
    FAIL(500),

    ;

    private Integer code;

    ResCodeEnum(Integer code) {
        this.code = code;
    }

    public Integer getCode() {
        return code;
    }
}
