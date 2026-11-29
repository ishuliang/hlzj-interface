package com.hjk.init.hems.hemsinterface.domain.dto.common;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 危急值撤销请求DTO
 *
 * @author zlp
 * @since 2026/8/12
 */
@Data
@ApiModel("危急值撤销请求")
public class DangerValueCancelDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("体检编号")
    private String patientCode;

    @ApiModelProperty("危急值ID")
    private String dangerValueId;

    @ApiModelProperty("操作人ID")
    private String operateId;

    @ApiModelProperty("撤销原因")
    private String reason;
}
