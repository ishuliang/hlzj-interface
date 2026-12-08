package com.hjk.init.hems.hemsinterface.dto.Hjk;

import io.swagger.v3.oas.annotations.media.Schema;

/** 仅用于展示 Message 业务的具体请求结构；实际入口仍按 BusinessMethod 动态解析 data。 */
@Schema(description = "BusinessMethod=Message 时的请求示例")
public class MessageRequestDocumentation extends ReqWrapperDTO<MessageData> {
    @Override
    @com.fasterxml.jackson.annotation.JsonProperty("BusinessMethod")
    @Schema(description = "短信发送业务标识", required = true, allowableValues = {"Message"}, example = "Message")
    public String getBusinessMethod() {
        return super.getBusinessMethod();
    }
}
