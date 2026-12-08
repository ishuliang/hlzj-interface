package com.hjk.init.hems.hemsinterface.domain.dto.beijing;

import lombok.Data;

@Data
public class TrInspectionConclusionParam {
    /**
     * 体检结论id
     */
    private Integer patientConclusionId;

    /**
     * 体检结论名称
     */
    private String conclusionName;

    /**
     * 父结论id
     */
    private Integer pPatientConclusionId;

    /**
     *  结论分类 结论分类：1=诊断、2=其他
     */
    private String conclusionClass;

    /**
     * 建议
     */
    private String suggest;

    /**
     * 结论顺序
     */
    private Integer conclusionOrder;

    /**
     * 疾病解释
     */
    private String diseaseExplain;

    /**
     * 1=合并结论 2=被合并结论 0=未合并结论
     */
    private Integer isMerge;




}
