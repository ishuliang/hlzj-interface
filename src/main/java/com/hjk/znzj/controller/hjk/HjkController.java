package com.hjk.znzj.controller.hjk;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hjk.znzj.common.Constants;
import com.hjk.znzj.dto.Hjk.HjkResponse;
import com.hjk.znzj.dto.Hjk.MessageData;
import com.hjk.znzj.dto.Hjk.ReqWrapperDTO;
import com.hjk.znzj.dto.sms.SendSmsResponse;
import com.hjk.znzj.exception.HjkException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import com.hjk.znzj.service.sms.SmsService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
public class HjkController {
    private final SmsService smsService;
    private final ObjectMapper objectMapper;

    public HjkController(SmsService smsService, ObjectMapper objectMapper) {
        this.smsService = smsService;
        this.objectMapper = objectMapper;
    }

    @PostMapping(value = Constants.HJK, consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<HjkResponse<?>> dispatch(@RequestBody ReqWrapperDTO<JsonNode> input) {

        String businessMethod = input.getBusinessMethod();
        if (!StringUtils.hasText(businessMethod)) {
            throw new HjkException(400, "BusinessMethod 不能为空");
        }
        switch (businessMethod) {
            case "Message":
                MessageData data = readMessageData(input.getData());
                return sendMessage(data);
            default:
                throw new HjkException(400, "不支持的 BusinessMethod");
        }

    }


    private ResponseEntity<HjkResponse<?>> sendMessage(MessageData data) {
        SendSmsResponse response = smsService.sendMessage(data.getPhone(), data.getContent());
        String message = response.getMessage();
        return ResponseEntity.ok(new HjkResponse<>("200", StringUtils.hasText(message) ? message : "成功", response, ""));
    }


    private MessageData readMessageData(JsonNode data) {
        if (data == null || !data.isObject()) {
            throw new HjkException("Message 的 data 必须是 JSON 对象");
        }
        try {
            return objectMapper.treeToValue(data, MessageData.class);
        } catch (JsonProcessingException failure) {
            throw new HjkException("Message 的 data 格式不正确");
        }
    }

    @ExceptionHandler(HjkException.class)
    public ResponseEntity<HjkResponse<?>> handleHjkException(HjkException failure) {
        return ResponseEntity.ok()
                .body(new HjkResponse<>("-1", failure.getMessage(), "", ""));
    }

}
