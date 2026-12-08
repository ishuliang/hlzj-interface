package com.hjk.init.hems.hemsinterface.controller.kangping.kangping;

import com.hjk.init.hems.hemsinterface.exceptions.KangpingBusinessFailure;
import com.hjk.init.hems.hemsinterface.exceptions.SecurityFailure;
import com.hjk.init.hems.hemsinterface.exceptions.MyBusinessException;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.RestClientException;

/** 仅处理康平业务异常，沿用当前项目错误响应，不影响其他医院和权限处理。 */
@Slf4j
@RestControllerAdvice(basePackageClasses = ExamIntegrationController.class)
@org.springframework.context.annotation.Profile({"shijitan", "shijitan-dev"})
public class KangpingExceptionHandler {
    /** 非法 JSON 在进入业务前转换为 400；加密入口的业务错误由过滤器加密。 */
    @ExceptionHandler({org.springframework.http.converter.HttpMessageNotReadableException.class,
            IllegalArgumentException.class})
    public ResponseEntity<Map<String, String>> invalidRequest(Exception failure) {
        return securityFailure(new SecurityFailure(400, "INVALID_REQUEST", "请求参数格式不正确"));
    }

    @ExceptionHandler(KangpingBusinessFailure.class)
    public ResponseEntity<Map<String, Object>> businessFailure(KangpingBusinessFailure failure) {
        Map<String, Object> body = new java.util.LinkedHashMap<>();
        body.put("code", 0);
        body.put("message", failure.getMessage());
        return ResponseEntity.status(502).body(body);
    }

    @ExceptionHandler(SecurityFailure.class)
    public ResponseEntity<Map<String, String>> securityFailure(SecurityFailure failure) {
        return ResponseEntity.status(failure.getStatus()).body(failure.body());
    }

    @ExceptionHandler(RestClientException.class)
    public ResponseEntity<Map<String, String>> upstreamFailure(RestClientException failure) {
        log.warn("调用康平体软失败，异常类型={}", failure.getClass().getSimpleName());
        return securityFailure(new SecurityFailure(502, "KANGPING_UPSTREAM_ERROR", "调用体软接口失败"));
    }

    @ExceptionHandler(MyBusinessException.class)
    public ResponseEntity<Map<String, String>> importFailure(MyBusinessException failure) {
        log.warn("module=business operation=importExamData exceptionType={}", failure.getClass().getSimpleName());
        return securityFailure(new SecurityFailure(502, "KANGPING_IMPORT_ERROR", "体检数据录入失败"));
    }
}
