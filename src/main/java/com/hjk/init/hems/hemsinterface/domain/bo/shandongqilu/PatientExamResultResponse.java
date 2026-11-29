package com.hjk.init.hems.hemsinterface.domain.bo.shandongqilu;

import com.hjk.init.hems.hemsinterface.domain.bo.PatientInfoDataResponse;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-12-16 10:47
 */
@NoArgsConstructor
@AllArgsConstructor
public class PatientExamResultResponse {

    private Integer code;

    private String message;

    private PatientInfoDataResponse rsp;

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

    public PatientInfoDataResponse getRsp() {
        return rsp;
    }

    public void setRsp(PatientInfoDataResponse rsp) {
        this.rsp = rsp;
    }
}
