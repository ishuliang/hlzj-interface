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
 * @ClassName HealthGuidance.java
 * @Description 健康指导
 * @createTime 2024年03月26日 14:26:00
 */
@ApiModel(description = "健康指导")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class HealthGuidance implements Serializable {

    @ApiModelProperty(value = "疾病名称", required = true)
    private String diseaseName;

    @ApiModelProperty(value = "健康指导", required = true)
    private String guidance;

    @ApiModelProperty(value = "顺序号 按照报告上的顺序", required = true)
    private Integer diseaseOrder;
}
