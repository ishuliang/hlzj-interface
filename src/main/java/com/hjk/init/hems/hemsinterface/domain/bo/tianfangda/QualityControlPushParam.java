package com.hjk.init.hems.hemsinterface.domain.bo.tianfangda;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 质控数据推送参数（按体检号 + 科室查询后推送三方）
 *
 * @author zlp
 * @since 2026/2/28
 */
@Data
@ApiModel("质控数据推送参数")
public class QualityControlPushParam implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("体检号")
    private String patientCode;

    @ApiModelProperty("科室编码（三方编码，由主检内部科室ID转换）")
    private String idDepart;

    @ApiModelProperty("科室名称")
    private String departName;

    @ApiModelProperty("质控数据列表")
    private List<QualityControlDataParam> qualityControlData;
}
