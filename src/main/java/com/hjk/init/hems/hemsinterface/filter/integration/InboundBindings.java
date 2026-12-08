package com.hjk.init.hems.hemsinterface.filter.integration;

import com.hjk.init.hems.hemsinterface.annotation.crypto.Sm4Envelope;
import com.hjk.init.hems.hemsinterface.annotation.integration.IntegrationInbound;
import com.hjk.init.hems.hemsinterface.config.integration.IntegrationSecurityProperties;
import com.hjk.init.hems.hemsinterface.config.integration.SecurityRegistry;
import com.hjk.init.hems.hemsinterface.controller.token.TokenController;
import com.hjk.init.hems.hemsinterface.domain.integration.DirectionPolicy;
import com.hjk.init.hems.hemsinterface.util.integration.SecurityChecks;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import lombok.Getter;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

@lombok.extern.slf4j.Slf4j
public final class InboundBindings implements SmartInitializingSingleton {
    private final SecurityRegistry registry;
    private final RequestMappingHandlerMapping mappings;
    private final Map<HandlerMethod, Binding> bindings = new HashMap<>();

    public InboundBindings(SecurityRegistry registry, RequestMappingHandlerMapping mappings) {
        this.registry = registry;
        this.mappings = mappings;
    }

    @Override
    public void afterSingletonsInstantiated() {
        Map<String, IntegrationSecurityProperties.Route> configured = new HashMap<>();
        registry.snapshot().getRoutes().forEach(route -> {
            SecurityChecks.require(configured.put(route.getHandler(), route) == null, "重复的接口绑定");
        });
        Set<String> found = new HashSet<>();
        new HashSet<>(mappings.getHandlerMethods().values()).forEach(handler -> {
            String name = handler.getBeanType().getName() + "#" + handler.getMethod().getName();
            IntegrationSecurityProperties.Route route = configured.get(name);
            if (route != null) {
                SecurityChecks.require(found.add(name), "本地绑定不允许重载方法或重复映射");
            }
            Binding binding = resolve(handler, route);
            if (binding != null) {
                bindings.put(handler, binding);
                log.info("module=crypto handler={} partner={} operation={} encrypted={}",
                        name, binding.getPolicy().getPartner(), binding.getOperation(), binding.isCrypto());
            }
        });
        SecurityChecks.require(found.containsAll(configured.keySet()), "本地绑定的控制器方法不存在或未启用");
    }

    private Binding resolve(HandlerMethod handler, IntegrationSecurityProperties.Route route) {
        IntegrationInbound endpoint = metadata(handler, IntegrationInbound.class);
        Sm4Envelope crypto = metadata(handler, Sm4Envelope.class);
        if (route == null && endpoint == null && crypto == null) {
            return null;
        }
        SecurityChecks.require(handler.getBeanType() != TokenController.class, "Token 获取端点不能绑定业务策略");
        SecurityChecks.require(route != null || endpoint != null, "安全标识缺少对接方绑定");
        if (route != null && endpoint != null) {
            SecurityChecks.require(route.getPartner().equals(endpoint.partner())
                    && route.getOperation().equals(endpoint.operation()), "配置与注解绑定冲突");
        }
        String partner = route == null ? endpoint.partner() : route.getPartner();
        String operation = route == null ? endpoint.operation() : route.getOperation();
        boolean useCrypto = route == null ? crypto != null && crypto.enabled() : route.isCrypto();
        registry.operation(partner, operation);
        DirectionPolicy policy = registry.policy(partner, true);
        if (useCrypto) {
            validateJsonHandler(handler);
        }
        return new Binding(policy, operation, useCrypto && policy.isCryptoEnabled());
    }

    private void validateJsonHandler(HandlerMethod handler) {
        boolean json = metadata(handler, ResponseBody.class) != null;
        boolean hasBody = false;
        for (org.springframework.core.MethodParameter parameter : handler.getMethodParameters()) {
            hasBody |= parameter.hasParameterAnnotation(RequestBody.class);
            SecurityChecks.require(!javax.servlet.ServletResponse.class.isAssignableFrom(parameter.getParameterType()),
                    "加密端点不支持直接写入响应");
        }
        Class<?> result = handler.getMethod().getReturnType();
        if (org.springframework.http.ResponseEntity.class.isAssignableFrom(result)) {
            result = org.springframework.core.ResolvableType.forMethodReturnType(handler.getMethod()).getGeneric(0).resolve(Object.class);
        }
        SecurityChecks.require(json && hasBody && result != Void.TYPE
                && result != byte[].class && !org.springframework.core.io.Resource.class.isAssignableFrom(result)
                && !java.io.InputStream.class.isAssignableFrom(result)
                && !java.util.concurrent.Callable.class.isAssignableFrom(result)
                && !org.springframework.web.context.request.async.DeferredResult.class.isAssignableFrom(result)
                && !org.springframework.web.servlet.mvc.method.annotation.ResponseBodyEmitter.class.isAssignableFrom(result)
                && !org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody.class.isAssignableFrom(result),
                "SM4 仅支持完整 JSON 请求和同步 JSON 响应端点");
    }

    private <AnnotationType extends java.lang.annotation.Annotation> AnnotationType metadata(
            HandlerMethod handler, Class<AnnotationType> annotation) {
        AnnotationType method = AnnotatedElementUtils.findMergedAnnotation(handler.getMethod(), annotation);
        return method == null ? AnnotatedElementUtils.findMergedAnnotation(handler.getBeanType(), annotation) : method;
    }

    public Binding get(HandlerMethod handler) {
        HandlerMethod original = handler.getResolvedFromHandlerMethod();
        return bindings.get(original == null ? handler : original);
    }

    @Getter
    public static final class Binding {
        private final DirectionPolicy policy;
        private final String operation;
        private final boolean crypto;

        Binding(DirectionPolicy policy, String operation, boolean crypto) {
            this.policy = policy;
            this.operation = operation;
            this.crypto = crypto;
        }
    }
}
