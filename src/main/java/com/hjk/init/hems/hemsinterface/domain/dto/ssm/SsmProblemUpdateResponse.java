package com.hjk.init.hems.hemsinterface.domain.dto.ssm;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import io.swagger.annotations.ApiParam;
import lombok.Data;

import java.util.List;

@Data
@ApiModel(value = "自助机题目及选项response")
public class SsmProblemUpdateResponse {
    private Integer idPro;

    @ApiModelProperty("问卷名称")
    private String firstTitle;

    @ApiModelProperty("二级标题")
    private String secondTitle;

    @ApiModelProperty("问卷说明")
    private String description;

    @ApiModelProperty("是否显示说明")
    private Integer isDescription;

    @ApiModelProperty("是否启用")
    private Integer isState;

    @ApiModelProperty("创建人id")
    private Integer idCreate;

    @ApiModelProperty("创建人名")
    private String createName;

    @ApiModelProperty("创建时间")
    private String createTime;

    @ApiParam("题目+选项详情")
    List<SsmProSubjectVo> ssmProSubjectVos;
}
