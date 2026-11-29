package com.hjk.init.hems.hemsinterface.domain.dto;

import lombok.Data;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName DiseaseInfo.java
 * @Description 疾病解释
 * @createTime 2024年08月07日 11:34:00
 */
@Data
public class DiseaseInfo {

    /**
     * 疾病名称
     */
    private String diseaseName;

    /**
     * 疾病解释
     */
    private String diseaseExplain;

    /**
     * 顺序号 按照报告上的顺序
     */
    private Integer diseaseOrder;


    /**
     * 结论id
     */
    private Integer patientConclusionId;
    /**
     * 父结论id
     */
    private Integer pPatientConclusionId;
    /**
     * 1=合并结论 2=被合并结论 0=未合并结论
     */
    private Integer isMerge;
}
