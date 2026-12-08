package com.hjk.init.hems.hemsinterface.domain.bo;

import lombok.Builder;
import lombok.Data;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName TianRuiResponse.java
 * @Description 天瑞返回结果
 * @createTime 2024年06月19日 14:06:00
 */
@Data
@Builder
public class ApiResponse<T> {

    /**
     * 返回状态 1=成功 0=失败
     */
    private Integer code;

    /**
     * 返回信息
     */
    private String message;

    private T data;


    /**
     * 是否成功
     * @return
     */
    public Boolean isSuccess() {
        return code == 200;
    }

    /**
     * 成功
     * @param message
     * @return
     */
    public static ApiResponse ok(String message) {
        return ApiResponse.builder().code(200).message(message).build();
    }

    public static <T> ApiResponse ok(String message, T data) {
        return ApiResponse.builder().code(200).message(message).data(data).build();
    }

    /**
     * 失败
     * @param message
     * @return
     */
    public static ApiResponse fail(String message) {
        return ApiResponse.builder().code(500).message(message).build();
    }
}
