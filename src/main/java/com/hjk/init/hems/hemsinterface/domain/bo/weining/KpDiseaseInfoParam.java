package com.hjk.init.hems.hemsinterface.domain.bo.weining;



import lombok.Data;

import java.io.Serializable;

/**
 * @author zlp
 * @description
 * @since 2025/5/23
 */
@Data
public class KpDiseaseInfoParam implements Serializable {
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
    private String diseaseOrder;


    /**
     * 结论id
     */
    private String patientConclusionId;
    /**
     * 父结论id
     */
    private String pPatientConclusionId;
    /**
     * 1=合并结论 2=被合并结论 0=未合并结论
     */
    private String isMerge;

    /**
     * 乙肝标识，结论名含「乙肝」为 true
     */
    private Boolean isHepatitisb;

    /**
     * 危急值标识，结论 isDangerValue=1 为 true
     */
    private Boolean dangerValue;
}
