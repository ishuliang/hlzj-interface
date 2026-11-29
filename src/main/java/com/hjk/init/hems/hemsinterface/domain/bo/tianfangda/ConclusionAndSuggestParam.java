package com.hjk.init.hems.hemsinterface.domain.bo.tianfangda;

import io.swagger.annotations.ApiModel;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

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
     * 子结论排序
     */
    private Integer subDisplayOrder;

    /**
     * 子结论是否是合并规则中的主标识 1=是 0=无
     */
    private Integer subIsMaster;

    /**
     * 结论名和依据合并后的结果
     */
    private String conclusionMergeBasis;

    /**
     * 结论添加方式
     */
    private Integer addType;

    /**
     * 健康问题分类：1=主要，2=次要，3=其他
     */
    private Integer healthProblemType;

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

    /**
     * 三方项目id
     */
    private List<String> itemIds;

    /**
     * 三方厂商科室编码
     */
    private List<String> deptCodes;

    /**
     * 三方厂商收费项编码
     */
    private List<String> feeItemCodes;

    /**
     * 收费项对应的小结字段
     */
    private List<String> feeItemSummaries;
}
