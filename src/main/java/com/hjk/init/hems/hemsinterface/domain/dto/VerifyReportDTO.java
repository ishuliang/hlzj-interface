package com.hjk.init.hems.hemsinterface.domain.dto;

import lombok.Data;

import java.util.List;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName VerifyReportDTO.java
 * @Description 待校验报告
 * @createTime 2024年08月08日 07:55:00
 */
@Data
public class VerifyReportDTO {

    /**
     * 报告结论数据
     */
    private List<VerifyConclusionDTO> conclusions;
    /**
     * 初检医生id
     */
    private String firstInspectionDoctorId;
    /**
     * 初检时间
     */
    private String firstInspectionTime;
    /**
     * 0=初检未完成 1=初检完成
     */
    private Long state;
}
