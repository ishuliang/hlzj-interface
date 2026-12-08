package com.hjk.init.hems.hemsinterface.domain.bo.shandongqilu;

import com.hjk.init.hems.hemsinterface.domain.vo.UserDictRspVO;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-12-17 13:42
 */
public class SyncUserDictResponse {

    private Integer code;

    private String message;

    private UserDictRspVO rsp;


    public Integer getCode() {
        return code;
    }

    public void setCode(Integer code) {
        this.code = code;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public UserDictRspVO getRsp() {
        return rsp;
    }

    public void setRsp(UserDictRspVO rsp) {
        this.rsp = rsp;
    }
}
