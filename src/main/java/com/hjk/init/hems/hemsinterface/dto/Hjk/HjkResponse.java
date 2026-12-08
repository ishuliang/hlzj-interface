package com.hjk.init.hems.hemsinterface.dto.Hjk;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;

@Value
@JsonInclude(JsonInclude.Include.ALWAYS)
public class HjkResponse<T> {
    @Schema(description = "业务响应码", example = "200")
    String code;
    @Schema(description = "响应说明", example = "成功")
    String message;
    @Schema(description = "业务响应数据")
    T rsp;
    @Schema(description = "提示信息")
    String alertMsg;
}
