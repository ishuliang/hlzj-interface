package com.hjk.init.hems.hemsinterface.filter.token;

import com.hjk.init.hems.hemsinterface.exceptions.integration.SecurityFailure;
import com.hjk.init.hems.hemsinterface.util.integration.StrictJson;
import java.io.IOException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;

public final class TokenSecurityErrorHandler implements AuthenticationEntryPoint, AccessDeniedHandler {
    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException exception)
            throws IOException {
        response.setHeader("WWW-Authenticate", "Bearer");
        write(response, SecurityFailure.unauthorized());
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException exception)
            throws IOException {
        write(response, new SecurityFailure(403, "FORBIDDEN", "无当前接口访问权限"));
    }

    private void write(HttpServletResponse response, SecurityFailure failure) throws IOException {
        response.setStatus(failure.getStatus());
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");
        response.getOutputStream().write(StrictJson.write(failure.body()));
    }
}
