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
 * @Date 2025/1/14 15:58
 * @Version V1.0
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "主检结论响应", description = "主检结论响应")
public class ConclusionResponse {
    /**
     * 结论名称
     */
    @ApiModelProperty(value = "结论名称")
    private String conclusionName;

    /**
     * 重症级别
     */
    @ApiModelProperty(value = "重症级别")
    private Integer idSeverelevel;

    /**
     * 结论序号
     */
    @ApiModelProperty(value = "结论序号")
    private Integer conclusionOrder;

    @ApiModelProperty(value = "结论依据")
    private String conclusionBasis;

    /**
     * 建议
     */
    @ApiModelProperty(value = "建议")
    private String suggest;

    /**
     * 是否AI生成
     */
    @ApiModelProperty(value = "建议类型，是否由AI生成，1-是")
    private String suggestType;
}
