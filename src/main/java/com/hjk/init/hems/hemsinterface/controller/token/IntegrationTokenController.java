package com.hjk.init.hems.hemsinterface.controller.token;

import com.fasterxml.jackson.databind.JsonNode;
import com.hjk.init.hems.hemsinterface.config.integration.SecurityRegistry;
import com.hjk.init.hems.hemsinterface.domain.dto.token.TokenRequest;
import com.hjk.init.hems.hemsinterface.exceptions.integration.SecurityFailure;
import com.hjk.init.hems.hemsinterface.service.token.IntegrationTokenService;
import com.hjk.init.hems.hemsinterface.util.integration.BoundedBody;
import com.hjk.init.hems.hemsinterface.util.integration.SecurityChecks;
import com.hjk.init.hems.hemsinterface.util.integration.StrictJson;
import java.io.IOException;
import java.time.Clock;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import javax.servlet.http.HttpServletRequest;
import javax.validation.ConstraintViolation;
import javax.validation.Validator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController("integrationSecurityTokenController")
@ConditionalOnProperty(name = "integration-security.enabled", havingValue = "true")
@Slf4j
public class IntegrationTokenController {
    public static final String TOKEN_ENDPOINT = "/api/auth/token";
    private final IntegrationTokenService tokens;
    private final Validator validator;
    private final Clock clock;
    private final int requestsPerMinute;
    private long window;
    private final Map<String, Integer> attemptsBySource = new HashMap<>();

    @org.springframework.beans.factory.annotation.Autowired
    public IntegrationTokenController(IntegrationTokenService tokens, Validator validator, SecurityRegistry registry) {
        this(tokens, validator, registry, Clock.systemUTC());
    }

    public IntegrationTokenController(IntegrationTokenService tokens, Validator validator, SecurityRegistry registry, Clock clock) {
        this.tokens = tokens;
        this.validator = validator;
        this.clock = clock;
        requestsPerMinute = registry.snapshot().getTokenService().getRequestsPerMinute();
        SecurityChecks.require(requestsPerMinute > 0, "Token 入口限流配置无效");
    }

    @PostMapping(value = TOKEN_ENDPOINT, consumes = "application/json", produces = "application/json")
    public ResponseEntity<?> issue(HttpServletRequest request) throws IOException {
        try {
            limit(request);
            TokenRequest input = parse(request);
            return ResponseEntity.ok().header("Cache-Control", "no-store").body(tokens.issue(input));
        } catch (SecurityFailure failure) {
            log.warn("Token 请求失败 status={} code={}", failure.getStatus(), failure.body().get("code"));
            return ResponseEntity.status(failure.getStatus()).header("Cache-Control", "no-store").body(failure.body());
        }
    }

    private TokenRequest parse(HttpServletRequest request) throws IOException {
        byte[] bytes = BoundedBody.read(request.getInputStream(), 16384);
        TokenRequest model;
        try {
            JsonNode input = StrictJson.read(bytes);
            if (!input.isObject()) {
                log.warn("Token 参数校验失败 reason=JSON根节点必须是对象");
                throw new IllegalArgumentException();
            }
            for (String field : new String[]{"grant_type", "client_id", "client_secret"}) {
                if (!input.path(field).isTextual()) {
                    log.warn("Token 参数校验失败 field={} reason=字段缺失或不是字符串", field);
                    throw new IllegalArgumentException();
                }
            }
            model = StrictJson.MAPPER.treeToValue(input, TokenRequest.class);
        } catch (RuntimeException | com.fasterxml.jackson.core.JsonProcessingException failure) {
            log.warn("Token 请求解析失败 exceptionType={}", failure.getClass().getSimpleName());
            throw new SecurityFailure(400, "INVALID_REQUEST", "Token 请求参数不正确");
        }
        Set<ConstraintViolation<TokenRequest>> violations = validator.validate(model);
        if (!violations.isEmpty()) {
            Set<String> constraints = new TreeSet<>();
            for (ConstraintViolation<TokenRequest> violation : violations) {
                constraints.add(violation.getPropertyPath() + ":"
                        + violation.getConstraintDescriptor().getAnnotation().annotationType().getSimpleName());
            }
            String message = "Token 参数校验失败 constraints=" + constraints;
            throw new SecurityFailure(400, "INVALID_REQUEST", message);
        }
        return model;
    }

    private synchronized void limit(HttpServletRequest request) {
        long current = clock.millis() / 60000;
        if (current != window) {
            window = current;
            attemptsBySource.clear();
        }
        String source = request.getRemoteAddr();
        Integer previous = attemptsBySource.get(source);
        if (previous != null && previous >= requestsPerMinute
                || previous == null && attemptsBySource.size() >= 4096) {
            log.warn("Token 请求被限流 reason={} requestsPerMinute={}",
                    previous == null ? "来源数量达到上限" : "单来源请求频率超过上限", requestsPerMinute);
            throw new SecurityFailure(429, "TOO_MANY_REQUESTS", "请求过于频繁");
        }
        attemptsBySource.put(source, previous == null ? 1 : previous + 1);
    }

}
