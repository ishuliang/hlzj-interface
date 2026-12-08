package com.hjk.init.hems.hemsinterface.domain.dto.ssm;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import io.swagger.annotations.ApiParam;
import lombok.Data;

import java.util.List;

@Data
@ApiModel(value = "自助机问卷主题与题目及选项")
public class SsmProblemUpdateRequest {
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
    @ApiParam("问卷题目及答案")
    private List<SsmProSubjectVo> ssmProSubjectVos;
}
