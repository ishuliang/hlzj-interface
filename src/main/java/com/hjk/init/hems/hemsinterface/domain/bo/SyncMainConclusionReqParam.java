package com.hjk.init.hems.hemsinterface.domain.bo;

import com.alibaba.fastjson.annotation.JSONField;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-08-28 14:09
 */
@Data
public class SyncMainConclusionReqParam {

    private String patientId;

    private Integer state;

    @JSONField(name = "pe_visit_id")
    @JsonProperty("pe_visit_id")
    private Integer visitId;

    /**
     * 初检医生id
     */
    private String firstExamCode;

    /**
     * 初检时间
     */
    private String firstExamTime;

    /**
     * 终检医生id
     */
    private String finalExamCode;

    /**
     * 终检时间
     */
    private String finalExamTime;

    private List<SyncMainConclusionParam> diseaseInfoSuggest;

}