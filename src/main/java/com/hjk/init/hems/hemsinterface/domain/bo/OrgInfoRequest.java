package com.hjk.init.hems.hemsinterface.domain.bo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName OrgInfoRequest.java
 * @Description 单位信息
 * @createTime 2024年03月04日 09:35:00
 */
@ApiModel(description = "单位信息")
@Data
public class OrgInfoRequest {

    @ApiModelProperty(value = "单位id", required = true)
    private String orgId;

    @ApiModelProperty(value = "单位编码")
    private String idOrg;

    @ApiModelProperty(value = "单位名称", required = true)
    private String orgName;

    @ApiModelProperty(value = "单位简称")
    private String orgShortName;

    @ApiModelProperty(value = "单位代码编号，如无单位编码默认取单位标识")
    private String orgCode;

    @ApiModelProperty(value = "体检单位次数")
    private String orgVisitId;
}
