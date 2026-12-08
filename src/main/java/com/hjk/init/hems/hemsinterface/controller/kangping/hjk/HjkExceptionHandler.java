package com.hjk.init.hems.hemsinterface.controller.kangping.hjk;

import com.hjk.init.hems.hemsinterface.dto.Hjk.HjkResponse;
import com.hjk.init.hems.hemsinterface.exceptions.HjkException;
import com.hjk.init.hems.hemsinterface.exceptions.SecurityFailure;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** 短信业务入口统一错误协议；回调入口自行保持平台要求的确认响应。 */
@Slf4j
@RestControllerAdvice(basePackageClasses = HjkController.class)
@org.springframework.context.annotation.Profile({"shijitan", "shijitan-dev"})
public class HjkExceptionHandler {
    @ExceptionHandler(HjkException.class)
    public ResponseEntity<HjkResponse<?>> business(HjkException failure) {
        log.warn("module=sms status={} code={}", failure.getStatus(), failure.getCode());
        return error(failure.getStatus(), failure.getCode(), failure.getMessage());
    }

    @ExceptionHandler(SecurityFailure.class)
    public ResponseEntity<HjkResponse<?>> security(SecurityFailure failure) {
        return error(failure.getStatus(), failure.body().get("code"), failure.getMessage());
    }

    @ExceptionHandler({IllegalArgumentException.class, HttpMessageNotReadableException.class})
    public ResponseEntity<HjkResponse<?>> invalid(Exception failure) {
        return error(400, "INVALID_REQUEST", failure instanceof HttpMessageNotReadableException
                ? "请求体必须是有效的 JSON 对象" : "请求参数格式不正确");
    }

    private ResponseEntity<HjkResponse<?>> error(int status, String code, String message) {
        return ResponseEntity.status(status).body(new HjkResponse<>(String.valueOf(status), message, "", ""));
    }
}
