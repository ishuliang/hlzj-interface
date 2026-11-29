package com.hjk.init.hems.hemsinterface.domain.wj;

import lombok.Data;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName VwConclusion.java
 * @Description 天瑞字典结论
 * @createTime 2024年06月25日 14:21:00
 */
@Data
public class VwConclusion {

    /**
     * 结论id
     */
    private String conclusionId;

    /**
     * 结论名称
     */
    private String conclusionName;

    /**
     * 结论建议
     */
    private String suggest;

    /**
     * 结论颜色=严重等级 （颜色1=严重等级5，正好相反）
     */
    private String color;

    /**
     * 健康问题分类 1=主要 2=一般
     */
    private Integer healthProblemType;

    /**
     * 健康指导
     */
    private String healthGuide;

    /**
     * 有效状态 1=有效 0=无效
     */
    private Integer status;
}
