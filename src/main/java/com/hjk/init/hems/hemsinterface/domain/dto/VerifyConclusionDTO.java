package com.hjk.init.hems.hemsinterface.domain.dto;

import lombok.Data;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName VerifyConclusionDTO.java
 * @Description 待校验结论
 * @createTime 2024年08月08日 07:58:00
 */
@Data
public class VerifyConclusionDTO {

    /**
     * 结论名
     */
    private String conclusionName;
    /**
     * 结论顺序
     */
    private String conclusionOrder;
    /**
     * 疾病解释
     */
    private String diseaseExplain;
    /**
     * 1=合并结论 2=被合并结论 0=未合并结论
     */
    private Integer isMerge;
    /**
     * 父结论id
     */
    private String patientConclusionId;
    /**
     * 父结论id
     */
    private String pPatientConclusionId;
    /**
     * 建议
     */
    private String suggest;
}
