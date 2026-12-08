package com.hjk.init.hems.hemsinterface.dto.Hjk;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReqWrapperDTO<REQ> {
    @JsonProperty("BusinessMethod")
    @Schema(description = "业务方法，当前支持 Message（短信发送）", required = true, example = "Message")
    private String businessMethod;

    /** 体检编号。 */
    @JsonProperty("BusinessCode")
    @Schema(description = "体检编号", example = "12345")
    private String businessCode;

    @JsonProperty("DepartType")
    @Schema(description = "科室类型", example = "01")
    private String departType;

    @Schema(description = "业务参数；Message 时包含 patientName、phone、content", required = true)
    private REQ data;
}
