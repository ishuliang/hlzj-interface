package com.hjk.init.hems.hemsinterface.controller.kangping;

import com.hjk.init.hems.hemsinterface.domain.bo.KangPingResponse;
import com.hjk.init.hems.hemsinterface.exceptions.KangpingBusinessFailure;
import com.hjk.init.hems.hemsinterface.exceptions.KangpingException;
import com.hjk.init.hems.hemsinterface.exceptions.MyBusinessException;
import com.hjk.init.hems.hemsinterface.exceptions.SecurityFailure;
import com.hjk.init.hems.hemsinterface.exceptions.TokenException;
import javax.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.RestClientException;

/** 仅处理康平业务异常，沿用当前项目错误响应，不影响其他医院和权限处理。 */
@Slf4j
@RestControllerAdvice(assignableTypes = {KangPingController.class, KangPingSyncController.class})
@org.springframework.context.annotation.Profile({"shijitan", "shijitan-dev"})
public class KangPingExceptionHandler {
    /** 非法 JSON 在进入业务前转换为 400；加密入口的业务错误由过滤器加密。 */
    @ExceptionHandler({org.springframework.http.converter.HttpMessageNotReadableException.class,
            IllegalArgumentException.class})
    public KangPingResponse<Void> invalidRequest(Exception failure, HttpServletResponse response) {
        return failure(response, 400, 400, "请求参数格式不正确");
    }

    @ExceptionHandler(KangpingBusinessFailure.class)
    public KangPingResponse<Void> businessFailure(KangpingBusinessFailure failure, HttpServletResponse response) {
        return failure(response, 502, 0, failure.getMessage());
    }

    @ExceptionHandler(KangpingException.class)
    public KangPingResponse<Void> kangping(KangpingException failure, HttpServletResponse response) {
        return failure(response, failure.getStatus(), failure.getCode(), failure.getMessage());
    }

    @ExceptionHandler(SecurityFailure.class)
    public KangPingResponse<Void> security(SecurityFailure failure, HttpServletResponse response) {
        return failure(response, failure.getStatus(), failure.getStatus(), failure.getMessage());
    }

    @ExceptionHandler(TokenException.class)
    public KangPingResponse<Void> token(TokenException failure, HttpServletResponse response) {
        return failure(response, failure.getStatus(), failure.getStatus(), failure.getMessage());
    }

    @ExceptionHandler(RestClientException.class)
    public KangPingResponse<Void> upstreamFailure(RestClientException failure, HttpServletResponse response) {
        log.warn("调用康平体软失败，异常类型={}", failure.getClass().getSimpleName());
        return failure(response, 502, 502, "调用体软接口失败");
    }

    @ExceptionHandler(MyBusinessException.class)
    public KangPingResponse<Void> importFailure(MyBusinessException failure, HttpServletResponse response) {
        log.warn("module=business operation=importExamData exceptionType={}", failure.getClass().getSimpleName());
        return failure(response, 502, 502, "体检数据录入失败");
    }

    private KangPingResponse<Void> failure(HttpServletResponse response, int status, int code, String message) {
        response.setStatus(status);
        KangPingResponse<Void> body = new KangPingResponse<>();
        body.setCode(code);
        body.setMessage(message);
        return body;
    }
}
