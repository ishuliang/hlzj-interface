package com.hjk.init.hems.hemsinterface.domain.bo;

import io.swagger.annotations.ApiModelProperty;
import java.io.Serializable;
import lombok.Data;

@Data
public class DeptItemCheckUrl implements Serializable {
    @ApiModelProperty(value = "科室结果文件链接")
    private String deptCheckFileUrl;

    @ApiModelProperty(value = "科室结果文件类型")
    private String deptCheckFileType;

    @ApiModelProperty(value = "科室结果文件名称")
    private String deptCheckFileName;
}
