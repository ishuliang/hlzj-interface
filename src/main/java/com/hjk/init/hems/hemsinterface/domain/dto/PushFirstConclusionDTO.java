package com.hjk.init.hems.hemsinterface.domain.dto;

import lombok.Data;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName PushFirstConclusionDTO.java
 * @Description 推送初检结论
 * @createTime 2024年06月05日 14:03:00
 */
@Data
public class PushFirstConclusionDTO {

    /**
     * 天瑞体检编号
     */
    private String idPatient;

    /**
     * 结论集合拼接 两个结论之间@@   不同字段之前##
     */
    private String conclusions;

    /**
     * 初检时间
     */
    private String firstInspectionTime;

    /**
     * 初检医生id
     */
    private String firstDoctorId;

    /**
     * 终检医生id
     */
    private String finalDoctorId;

    /**
     * 终检时间
     */
    private String finalInspectionTime;
    /**
     * 综述
     */
    private String review;

    /**
     * 返回状态 1=成功 0=失败
     */
    private Integer status;

    /**
     * 返回信息
     */
    private String message;
}
