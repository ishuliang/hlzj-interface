package com.hjk.init.hems.hemsinterface.domain.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName HealthGuidance.java
 * @Description 健康指导
 * @createTime 2024年03月26日 14:26:00
 */
@Data
public class HealthGuidance implements Serializable {

    /**
     * 客户编号
     */
    private String patientCode;

    /**
     * 疾病名称
     */
    private String diseaseName;

    /**
     * 健康指导
     */
    private String guidance;

    /**
     * 问题类型
     */
    private String type;

    /**
     * 顺序号 按照报告上的顺序
     */
    private Integer diseaseOrder;
}
