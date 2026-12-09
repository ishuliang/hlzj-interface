package com.hjk.init.hems.hemsinterface.dto.Hjk;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReqWrapperDTO<REQ> {
    @JsonProperty("BusinessMethod")

    private String businessMethod;

    /** 体检编号。 */
    @JsonProperty("BusinessCode")

    private String businessCode;

    @JsonProperty("DepartType")

    private String departType;

    private REQ data;
}
