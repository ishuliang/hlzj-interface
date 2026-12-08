package com.hjk.init.hems.hemsinterface.controller.token;

import com.hjk.init.hems.hemsinterface.common.Constants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.fasterxml.jackson.databind.JsonNode;
import com.hjk.init.hems.hemsinterface.config.token.TokenRegistry;
import com.hjk.init.hems.hemsinterface.dto.token.TokenRequest;
import com.hjk.init.hems.hemsinterface.exceptions.SecurityFailure;
import com.hjk.init.hems.hemsinterface.service.token.IntegrationTokenService;
import com.hjk.init.hems.hemsinterface.util.integration.BoundedBody;
import com.hjk.init.hems.hemsinterface.util.integration.SecurityChecks;
import com.hjk.init.hems.hemsinterface.util.integration.SecretValues;
import com.hjk.init.hems.hemsinterface.util.integration.StrictJson;
import java.io.IOException;
import java.time.Clock;
import java.util.HashMap;
import java.util.Map;
import javax.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.util.Assert;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController("integrationSecurityTokenController")
@ConditionalOnProperty(name = "api-token.enabled", havingValue = "true")
@Slf4j
@Tag(name = "Token 认证")
public class TokenController {
    private final IntegrationTokenService tokens;
    private final Clock clock;
    private final int requestsPerMinute;
    private long window;
    private final Map<String, Integer> attemptsBySource = new HashMap<>();

    @Autowired
    public TokenController(IntegrationTokenService tokens, TokenRegistry registry) {
        this(tokens, registry, Clock.systemUTC());
    }

    public TokenController(IntegrationTokenService tokens, TokenRegistry registry, Clock clock) {
        this.tokens = tokens;
        this.clock = clock;
        requestsPerMinute = registry.snapshot().getTokenService().getRequestsPerMinute();
        SecurityChecks.require(requestsPerMinute > 0, "Token 入口限流配置无效");
    }

    @Operation(summary = "获取访问 Token", description = "仅在 api-token.enabled=true 时启用。无需携带 Token，"
            + "使用分配的客户端凭据获取 access_token。后续受保护接口的 Authorization 请求头填写 Bearer 加空格再加 access_token。"
            + "响应包含 code、message、access_token、token_type、never_expire、expires_in（秒）、expires_at、expires_at_local。"
            + "调试永久模式下 never_expire=true、expires_in=-1、expires_at/expires_at_local=null，JWT 不包含 exp。",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = TokenRequest.class))))
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Token 签发成功"),
            @ApiResponse(responseCode = "400", description = "请求参数不正确"),
            @ApiResponse(responseCode = "401", description = "客户端凭据无效"),
            @ApiResponse(responseCode = "429", description = "请求过于频繁"),
            @ApiResponse(responseCode = "503", description = "签名服务不可用")})
    @PostMapping(value = Constants.TOKEN_ENDPOINT, consumes = "application/json", produces = "application/json")
    public ResponseEntity<?> issue(HttpServletRequest request) throws IOException {
        try {
            limit(request);
            TokenRequest input = parse(request);
            return ResponseEntity
                    .ok()
                    .header("Cache-Control", "no-store")
                    .body(tokens.issue(input));
        } catch (SecurityFailure failure) {
            log.warn("Token 请求失败 status={} code={}", failure.getStatus(), failure.body().get("code"));
            return ResponseEntity
                    .status(failure.getStatus())
                    .header("Cache-Control", "no-store")
                    .body(failure.body());
        }
    }

    private TokenRequest parse(HttpServletRequest request) throws IOException {
        // 限制16KB
        byte[] bytes = BoundedBody.read(request.getInputStream(), 16384);
        TokenRequest model;
        try {
            JsonNode input = StrictJson.read(bytes);
            Assert.isTrue(input.isObject(), "JSON根节点必须是对象");
            for (String field : new String[]{"grant_type", "client_id", "client_secret"}) {
                Assert.isTrue(input.path(field).isTextual(), field + "字段缺失或不是字符串");
            }
            model = StrictJson.MAPPER.treeToValue(input, TokenRequest.class);
            Assert.isTrue("client_credentials".equals(model.getGrantType()),
                    "grant_type必须是client_credentials");
            Assert.hasText(model.getClientId(), "client_id不能为空");
            Assert.isTrue(model.getClientId().length() <= 256, "client_id长度不能超过256");
            Assert.hasText(model.getClientSecret(), "client_secret不能为空");
            Assert.isTrue(SecretValues.utf8(model.getClientSecret()).length <= 72,
                    "client_secret不能超过72个UTF-8字节");
        } catch (RuntimeException | com.fasterxml.jackson.core.JsonProcessingException failure) {
            log.warn("Token 请求解析失败 exceptionType={}", failure.getClass().getSimpleName());
            throw new SecurityFailure(400, "INVALID_REQUEST", "Token 请求参数不正确");
        }
        return model;
    }

    /**
     * 限流：限制单个IP每分钟次数，以及每分钟IP数
     * @param request token请求入参
     */
    private synchronized void limit(HttpServletRequest request) {
        long current = clock.millis() / 60000;
        if (current != window) {
            window = current;
            attemptsBySource.clear();
        }
        int attemptsBySourceSize=64;
        String source = request.getRemoteAddr();
        Integer previous = attemptsBySource.get(source);
        if (previous != null && previous >= requestsPerMinute
                || previous == null && attemptsBySource.size() >= attemptsBySourceSize) {
            log.error("Token 请求被限流，原因={} ，单个ip每分钟限流={}次，每分钟限制ip{}个",
                    previous == null ? "来源数量达到上限" : "该IP来源请求频率超过上限", requestsPerMinute,attemptsBySourceSize);
            throw new SecurityFailure(429, "TOO_MANY_REQUESTS", "请求过于频繁");
        }
        attemptsBySource.put(source, previous == null ? 1 : previous + 1);
    }

}
