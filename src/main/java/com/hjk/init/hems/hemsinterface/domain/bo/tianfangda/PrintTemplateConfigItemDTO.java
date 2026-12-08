package com.hjk.init.hems.hemsinterface.domain.bo.tianfangda;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * @author zlp
 * @description
 * @since 2025/6/12
 */
@Data
public class PrintTemplateConfigItemDTO implements Serializable {
    private static final long serialVersionUID = -454973855129209798L;

    @ApiModelProperty("报告类型")
    private String reportType;
    @ApiModelProperty("报告名称")
    private String reportName;
    @ApiModelProperty("报告名称")
    private String reportSn;
    @ApiModelProperty("项目顺序")
    private String itemSn;
    @ApiModelProperty("项目名称")
    private String itemName;
    @ApiModelProperty("项目id")
    private String itemId;
}
