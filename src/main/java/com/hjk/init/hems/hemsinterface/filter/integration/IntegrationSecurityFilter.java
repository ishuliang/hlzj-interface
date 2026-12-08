package com.hjk.init.hems.hemsinterface.filter.integration;

import com.hjk.init.hems.hemsinterface.common.ResultData;
import com.hjk.init.hems.hemsinterface.domain.integration.DirectionPolicy;
import com.hjk.init.hems.hemsinterface.exceptions.SecurityFailure;
import com.hjk.init.hems.hemsinterface.service.crypto.EnvelopeService;
import com.hjk.init.hems.hemsinterface.util.integration.BoundedBody;
import com.hjk.init.hems.hemsinterface.util.integration.StrictJson;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.slf4j.MDC;
import javax.servlet.FilterChain;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.ServletException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerExecutionChain;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

@Slf4j
public final class IntegrationSecurityFilter extends OncePerRequestFilter {
    private final RequestMappingHandlerMapping mappings;
    private final InboundBindings bindings;
    private final EnvelopeService envelopes;

    public IntegrationSecurityFilter(RequestMappingHandlerMapping mappings, InboundBindings bindings,
                                     EnvelopeService envelopes) {
        this.mappings = mappings;
        this.bindings = bindings;
        this.envelopes = envelopes;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        InboundBindings.Binding binding;
        try {
            HandlerExecutionChain execution = mappings.getHandler(request);
            binding = execution != null && execution.getHandler() instanceof HandlerMethod
                    ? bindings.get((HandlerMethod) execution.getHandler()) : null;
        } catch (Exception failure) {
            SecurityFailure unavailable = SecurityFailure.unavailable();
            write(response, unavailable.getStatus(), StrictJson.write(unavailable.body()));
            return;
        }
        if (binding == null || !binding.isCrypto()) {
            chain.doFilter(request, response);
            return;
        }
        String previousTraceId = MDC.get("integrationTraceId");
        MDC.put("integrationTraceId", UUID.randomUUID().toString());
        try {
            executeEncrypted(request, response, chain, binding);
        } catch (SecurityFailure failure) {
            log.warn("traceId={} 接口={} 阶段=入站请求处理失败 内容类型={} 错误={}",
                    MDC.get("integrationTraceId"), binding.getOperation(), request.getContentType(), failure.body());
            write(response, failure.getStatus(), StrictJson.write(failure.body()));
        } finally {
            if (previousTraceId == null) {
                MDC.remove("integrationTraceId");
            } else {
                MDC.put("integrationTraceId", previousTraceId);
            }
        }
    }

    private void executeEncrypted(HttpServletRequest request, HttpServletResponse response, FilterChain chain,
                                  InboundBindings.Binding binding) throws IOException, ServletException {
        if (request.getContentType() == null || !request.getContentType().toLowerCase(java.util.Locale.ROOT)
                .matches("application/(?:[a-z0-9.+-]+\\+)?json(?:;.*)?")) {
            throw SecurityFailure.crypto();
        }
        DirectionPolicy policy = binding.getPolicy();
        byte[] encrypted = BoundedBody.read(request.getInputStream(), policy.maxEnvelopeBytes());
        log.info("traceId={} 接口={} 阶段=收到入参密文 请求路径={} 报文={}",
                MDC.get("integrationTraceId"), binding.getOperation(), request.getRequestURI(),
                new String(encrypted, StandardCharsets.UTF_8));
        byte[] plaintext = envelopes.decrypt(policy, encrypted);
        log.info("traceId={} 接口={} 阶段=入参解密完成 明文={}",
                MDC.get("integrationTraceId"), binding.getOperation(), new String(plaintext, StandardCharsets.UTF_8));
        JsonResponse buffered = new JsonResponse(response, policy.getMaxPlaintextBytes());
        try {
            chain.doFilter(new JsonRequest(request, plaintext), buffered);
        } catch (Exception failure) {
            // Preserve Spring Security status handling for encrypted endpoints.
            Throwable cause = failure;
            while (cause != null) {
                if (cause instanceof org.springframework.security.access.AccessDeniedException
                        || cause instanceof org.springframework.security.core.AuthenticationException) {
                    throw new ServletException(failure);
                }
                cause = cause.getCause();
            }
            log.warn("对接业务处理失败 对接方={} 接口={} 异常类型={}",
                    policy.getPartner(), binding.getOperation(), failure.getClass().getSimpleName());
            buffered.resetBuffer();
            buffered.setStatus(500);
            buffered.setContentType("application/json");
            buffered.getOutputStream().write(StrictJson.write(new ResultData<>(500, "业务处理失败")));
        }
        byte[] body = buffered.body();
        if (buffered.getContentType() == null || !buffered.getContentType().contains("json")) {
            throw SecurityFailure.unavailable();
        }
        log.info("traceId={} 接口={} 阶段=接口最终响应明文 状态码={} 明文={}",
                MDC.get("integrationTraceId"), binding.getOperation(), buffered.getStatus(),
                new String(body, StandardCharsets.UTF_8));
        byte[] responseEnvelope = envelopes.encrypt(policy, body);
        log.info("traceId={} 接口={} 阶段=接口实际返回密文 状态码={} 密文={}",
                MDC.get("integrationTraceId"), binding.getOperation(), buffered.getStatus(),
                new String(responseEnvelope, StandardCharsets.UTF_8));
        write(response, buffered.getStatus(), responseEnvelope);
    }

    private void write(HttpServletResponse response, int status, byte[] body) throws IOException {
        response.resetBuffer();
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");
        response.setContentLength(body.length);
        response.getOutputStream().write(body);
    }
}
