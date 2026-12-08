package com.hjk.init.hems.hemsinterface.domain;

import lombok.Data;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName ReportConclusionAndSuggest.java
 * @Description
 *   {
 *       "conclusionName": "string",
 *       "conclusionOrder": "string",
 * "deptCode": "string",
 * "diseaseExplain": "string",
 *       "suggest": "string",
 *       "patientConclusionId": 0,
 *       "pPatientConclusionId": 0,
 *       "isMerge": 0
 *     }
 * @createTime 2025年05月22日 11:36:00
 */
@Data
public class ReportConclusionAndSuggest {

    /**
     * 结论名
     */
    private String conclusionName;

    /**
     * 结论排序 按照报告上的顺序
     */
    private String conclusionOrder;

    /**
     * 科室编号
     */
    private String deptCode;

    /**
     * 疾病解释
     */
    private String diseaseExplain;

    /**
     * 结论建议
     */
    private String suggest;

    /**
     * 体检结论id
     */
    private Integer patientConclusionId;

    /**
     * 父体检结论id
     */
    private String pPatientConclusionId;

    /**
     * 是否合并 0=否、1=是
     */
    private Integer isMerge;

    /**
     * 结论分类 诊断、其他
     */
    private Integer conclusionClass;
}
