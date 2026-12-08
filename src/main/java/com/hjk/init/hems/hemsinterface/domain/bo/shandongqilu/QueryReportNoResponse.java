package com.hjk.init.hems.hemsinterface.domain.bo.shandongqilu;

import com.hjk.init.hems.hemsinterface.domain.bo.PatientCodeResponse;

import java.util.List;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-12-16 13:06
 */
public class QueryReportNoResponse {

    private Integer code;

    private String message;

    private List<PatientCodeResponse> rsp;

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

    public List<PatientCodeResponse> getRsp() {
        return rsp;
    }

    public void setRsp(List<PatientCodeResponse> rsp) {
        this.rsp = rsp;
    }
}
