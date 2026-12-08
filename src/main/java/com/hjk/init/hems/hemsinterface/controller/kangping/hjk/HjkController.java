package com.hjk.init.hems.hemsinterface.controller.kangping.hjk;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hjk.init.hems.hemsinterface.common.Constants;
import com.hjk.init.hems.hemsinterface.dto.Hjk.BusinessRequestDocumentation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.hjk.init.hems.hemsinterface.dto.Hjk.HjkResponse;
import com.hjk.init.hems.hemsinterface.dto.Hjk.MessageData;
import com.hjk.init.hems.hemsinterface.dto.Hjk.ReqWrapperDTO;
import com.hjk.init.hems.hemsinterface.dto.sms.SendSmsResponse;
import com.hjk.init.hems.hemsinterface.exceptions.SecurityFailure;
import com.hjk.init.hems.hemsinterface.service.shijitan.sms.SmsService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@Tag(name = "业务入口")
@org.springframework.context.annotation.Profile({"shijitan", "shijitan-dev"})
public class HjkController {
    private final SmsService smsService;
    private final ObjectMapper objectMapper;

    public HjkController(SmsService smsService, ObjectMapper objectMapper) {
        this.smsService = smsService;
        this.objectMapper = objectMapper;
    }

    @Operation(summary = "分发业务请求（当前支持短信发送）",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = BusinessRequestDocumentation.class),
                            examples = @ExampleObject(name = "Message", summary = "短信发送",
                                    value = "{\"BusinessMethod\":\"Message\",\"BusinessCode\":\"12345\","
                                            + "\"DepartType\":\"01\",\"data\":{\"patientName\":\"张三\","
                                            + "\"phone\":\"13800000000\",\"content\":\"请及时完成上报。\"}}"))))
    @PostMapping(value = Constants.HJK, consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<HjkResponse<?>> dispatch(@Parameter(hidden = true) @RequestBody ReqWrapperDTO<JsonNode> input) {

        String businessMethod = input.getBusinessMethod();
        if (!StringUtils.hasText(businessMethod)) {
            throw new SecurityFailure(400, "MISSING_BUSINESS_METHOD", "BusinessMethod 不能为空");
        }
        switch (businessMethod) {
            case "Message":
                MessageData data = readMessageData(input.getData());
                return sendMessage(data);
            default:
                throw new SecurityFailure(400, "UNSUPPORTED_BUSINESS_METHOD", "不支持的 BusinessMethod");
        }

    }


    private ResponseEntity<HjkResponse<?>> sendMessage(MessageData data) {
        SendSmsResponse response = smsService.sendMessage(data.getPhone(), data.getContent());
        String message = response.getMessage();
        if (response.hasFailed()) {
            log.warn("module=sms operation=send result=rejected");
            return ResponseEntity.status(502).body(new HjkResponse<>("-1", message, response, ""));
        }
        return ResponseEntity.ok(new HjkResponse<>("200", StringUtils.hasText(message) ? message : "成功", response, ""));
    }


    private MessageData readMessageData(JsonNode data) {
        if (data == null || !data.isObject()) {
            throw new IllegalArgumentException("Message 的 data 必须是 JSON 对象");
        }
        try {
            return objectMapper.treeToValue(data, MessageData.class);
        } catch (JsonProcessingException failure) {
            throw new IllegalArgumentException("Message 的 data 格式不正确");
        }
    }
}
