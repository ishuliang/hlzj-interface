package com.hjk.init.hems.hemsinterface.domain.dto.common;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 危急值同步/修改请求DTO
 *
 * @author zlp
 * @since 2026/8/12
 */
@Data
@ApiModel("危急值同步/修改请求")
public class DangerValueSyncDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("体检编号")
    private String patientCode;

    @ApiModelProperty("危急值ID，有值时更新，无值时新增")
    private String dangerValueId;

    @ApiModelProperty("检查项目名称")
    private String itemName;

    @ApiModelProperty("检查项目值")
    private String itemValue;

    @ApiModelProperty("危急值描述")
    private String description;

    @ApiModelProperty("检测时间")
    private String detectTime;

    @ApiModelProperty("预警时间")
    private String alertTime;
}
