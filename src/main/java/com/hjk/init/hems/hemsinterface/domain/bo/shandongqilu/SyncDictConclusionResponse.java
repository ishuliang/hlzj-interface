package com.hjk.init.hems.hemsinterface.domain.bo.shandongqilu;

import com.hjk.init.hems.hemsinterface.domain.dto.SyncConclusionDataDTO;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-12-17 14:27
 */
public class SyncDictConclusionResponse {

    private Integer code;

    private String message;

    private SyncConclusionDataDTO data;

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

    public SyncConclusionDataDTO getData() {
        return data;
    }

    public void setData(SyncConclusionDataDTO data) {
        this.data = data;
    }
}
