package com.hjk.init.hems.hemsinterface.domain.bo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @Description:
 * @Project hjk
 * @Copyright 2025 浙江禾连网络科技有限公司 All rights reserved.
 * @Author zilin
 * @Date 2025/1/14 16:02
 * @Version V1.0
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "报告状态", description = "报告状态")
public class ReportStatusResponse {

    /**
     * 报告编号
     */
    @ApiModelProperty(value = "报告编号")
    private String patientCode;


    /**
     * 状态 5 开始总检 6 已总检
     */
    @ApiModelProperty(value = "报告状态 5 开始总检 6 已总检")
    private String status;
}
