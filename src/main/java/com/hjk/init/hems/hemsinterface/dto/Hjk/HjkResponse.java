package com.hjk.init.hems.hemsinterface.dto.Hjk;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Value;

@Value
@JsonInclude(JsonInclude.Include.ALWAYS)
public class HjkResponse<T> {

    String code;

    String message;

    T rsp;

    String alertMsg;
}
