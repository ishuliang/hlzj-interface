package com.hjk.init.hems.hemsinterface.domain.dto;

import lombok.Data;

import java.util.List;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName PushConclusionDTO.java
 * @Description 推送报告
 * @createTime 2024年08月07日 11:31:00
 */
@Data
public class PushReportDTO {

    /**
     * 医师建议
     */
    private List<DiseaseInfoSuggestDTO> diseaseInfoSuggestDTO;

    /**
     * 体检人状态 0 未总检 1 已总检
     */
    private Integer state;

    /**
     * 体检人id
     */
    private String patientId;

    /**
     * 体检次数
     */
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



}
