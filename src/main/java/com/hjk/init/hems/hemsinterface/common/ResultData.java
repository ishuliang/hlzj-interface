package com.hjk.init.hems.hemsinterface.common;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ResultData<T> implements Serializable {

    private static final long serialVersionUID = 1477243682760927160L;

    //返回结果
    private T data;

    //错误信息
    private String msg;

    //是否成功，成功-ture，失败-false
    private boolean success;

    //0-成功, 非0-失败
    private Integer code;


    public ResultData(T data) {
        this.data = data;
        this.code = ResultCode.SUCCESS.getCode();
        this.msg = "";
        this.success = true;
    }

    public ResultData(T data, boolean success) {
        this.data = data;
        this.success = success;
        this.code = ResultCode.SUCCESS.getCode();
        if (!success) {
            this.code = ResultCode.SYSTERM.getCode();
        }
    }

    public ResultData(Integer code, String message) {
        this.data = null;
        this.code = code;
        this.msg = message;
        this.success = false;
    }

    public ResultData(Integer code, T data, String message) {
        this.data = data;
        this.code = code;
        this.msg = message;
        this.success = false;
    }

    public ResultData(Integer code, T data, String message, boolean success) {
        this.data = data;
        this.code = code;
        this.msg = message;
        this.success = success;
    }
}
