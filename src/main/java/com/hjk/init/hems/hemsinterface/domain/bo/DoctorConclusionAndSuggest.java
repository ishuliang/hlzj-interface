package com.hjk.init.hems.hemsinterface.domain.bo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName ConclusionAndSuggest.java
 * @Description 结论与建议数据
 * @createTime 2024年03月26日 14:23:00
 */
@ApiModel(description = "医生结论数据")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class DoctorConclusionAndSuggest implements Serializable {

    @ApiModelProperty(value = "结论名", required = true)
    private String conclusionName;

    @ApiModelProperty(value = "结论建议", required = true)
    private String suggest;

    @ApiModelProperty(value = "问题类型", required = true)
    private String type;

    @ApiModelProperty(value = "结论排序 按照报告上的顺序", required = true)
    private Integer conclusionOrder;

    @ApiModelProperty(value = "健康指导", required = true)
    private String guidance;
}
