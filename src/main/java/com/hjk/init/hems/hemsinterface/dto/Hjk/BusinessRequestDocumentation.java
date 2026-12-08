package com.hjk.init.hems.hemsinterface.dto.Hjk;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.DiscriminatorMapping;

/** 统一入口的文档模型；增加业务时同步扩展 oneOf 和 BusinessMethod 映射。 */
@Schema(description = "按 BusinessMethod 选择业务请求结构", oneOf = {MessageRequestDocumentation.class},
        discriminatorProperty = "BusinessMethod",
        discriminatorMapping = {@DiscriminatorMapping(value = "Message", schema = MessageRequestDocumentation.class)})
public class BusinessRequestDocumentation {
}
