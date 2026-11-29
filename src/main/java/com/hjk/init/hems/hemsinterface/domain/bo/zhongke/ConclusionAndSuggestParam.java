package com.hjk.init.hems.hemsinterface.domain.bo.zhongke;

import io.swagger.annotations.ApiModel;
import lombok.Data;

import java.io.Serializable;

/**
 * @author zlp
 * @description
 * @since 2025/5/15
 */
@Data
@ApiModel("结论建议")
public class ConclusionAndSuggestParam implements Serializable {
    /**
     * 结论名
     */
    private String conclusionName;

    /**
     * 结论建议
     */
    private String suggest;

    /**
     * 疾病名称
     */
    private String diseaseName;

    /**
     * 疾病解释
     */
    private String diseaseExplain;
    /**
     * 结论依据
     */
    private String conclusionBasis;

    /**
     * 结论排序 按照报告上的顺序
     */
    private String conclusionOrder;

    /**
     * 结论id
     */
    private String patientConclusionId;
    /**
     * 父结论id
     */
    private int pPatientConclusionId;
    /**
     * 1=合并结论 2=被合并结论 0=未合并结论
     */
    private int isMerge;

    private String deptCode;

    private String diseaseType;
}
