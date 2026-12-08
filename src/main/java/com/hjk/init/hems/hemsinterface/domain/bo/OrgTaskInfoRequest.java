package com.hjk.init.hems.hemsinterface.domain.bo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import java.io.Serializable;
import lombok.Data;

@Data
@ApiModel(description = "单位体检任务信息")
public class OrgTaskInfoRequest implements Serializable {
    @ApiModelProperty(value = "单位体检任务id")
    private String taskId;

    @ApiModelProperty(value = "单位体检任务编码")
    private String taskCode;

    @ApiModelProperty(value = "单位体检任务名称")
    private String taskName;

    @ApiModelProperty(value = "任务年度")
    private String taskYear;

    @ApiModelProperty(value = "任务开始日期")
    private String taskStartDate;

    @ApiModelProperty(value = "任务结束日期")
    private String taskEndDate;
}
