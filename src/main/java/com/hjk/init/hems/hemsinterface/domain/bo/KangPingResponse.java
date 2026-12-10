package com.hjk.init.hems.hemsinterface.domain.bo;

import lombok.Data;

import java.io.Serializable;

/** 康平接口响应，保留对端约定的 rsp 字段。 */
@Data
@com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
public class KangPingResponse<T> implements Serializable {
    private Integer code;
    private String message;
    private T rsp;

    public static <T> KangPingResponse<T> ok(String message) {
        return ok(message, null);
    }

    public static <T> KangPingResponse<T> ok(String message, T rsp) {
        KangPingResponse<T> response = new KangPingResponse<>();
        response.setCode(200);
        response.setMessage(message);
        response.setRsp(rsp);
        return response;
    }
    public static <T> KangPingResponse<T> fail(String message) {
        KangPingResponse<T> response = new KangPingResponse<>();
        response.setCode(-1);
        response.setMessage(message);
        return response;
    }
}
