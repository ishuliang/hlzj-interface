package com.hjk.init.hems.hemsinterface.domain.dto;

import lombok.Data;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName SyncConclusionDTO.java
 * @Description 同步结论DTO
 * @createTime 2024年08月08日 09:02:00
 */
@Data
public class SyncConclusionDetailDTO {

    /**
     * 体检编号
     */
    private String patientCode;

    /**
     * 结论唯一标识
     */
    private String conclusionCode;
    /**
     * 结论解释
     */
    private String conclusionExplain;
    /**
     * 结论名
     */
    private String conclusionName;
    /**
     * 结论建议
     */
    private String conclusionSuggest;
    /**
     * 异常表达式
     */
    private String expression;
    /**
     * 结论类型
     */
    private Integer advType;
    /**
     * 是否标星
     */
    private Integer isStar;
    /**
     * 优先级
     */
    private Integer priority;
    /**
     * 科室代码
     */
    private String deptCode;
    /**
     * 结论顺序
     */
    private String conclusionOrder;

    private String sortNo;
}
