package com.hjk.init.hems.hemsinterface.domain.dto;


import lombok.Data;

import java.io.Serializable;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName ConclusionAndSuggest.java
 * @Description 结论与建议数据
 * @createTime 2024年03月26日 14:23:00
 */
@Data
public class ConclusionAndSuggest implements Serializable {

    /**
     * 客户编号
     */
    private String patientCode;

    /**
     * 结论名
     */
    private String conclusionName;

    /**
     * 结论建议
     */
    private String suggest;

    /**
     * 问题类型
     */
    private String type;

    /**
     * 结论排序 按照报告上的顺序
     */
    private Integer conclusionOrder;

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
