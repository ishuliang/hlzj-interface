package com.hjk.znzj.filter.integration;

import com.hjk.znzj.common.ResultData;
import com.hjk.znzj.model.integration.DirectionPolicy;
import com.hjk.znzj.exception.SecurityFailure;
import com.hjk.znzj.service.crypto.EnvelopeService;
import com.hjk.znzj.util.integration.BoundedBody;
import com.hjk.znzj.util.integration.StrictJson;
import java.io.IOException;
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
        try {
            executeEncrypted(request, response, chain, binding);
        } catch (SecurityFailure failure) {
            write(response, failure.getStatus(), StrictJson.write(failure.body()));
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
        byte[] plaintext = envelopes.decrypt(policy, encrypted);
        log.debug("module=crypto operation={} phase=requestDecrypted", binding.getOperation());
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
            log.warn("对接业务处理失败 partner={} operation={} exceptionType={}",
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
        write(response, buffered.getStatus(), envelopes.encrypt(policy, body));
        log.debug("module=crypto operation={} phase=responseEncrypted status={}",
                binding.getOperation(), buffered.getStatus());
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
