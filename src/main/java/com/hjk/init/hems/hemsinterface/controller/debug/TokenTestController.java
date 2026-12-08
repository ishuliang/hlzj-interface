package com.hjk.init.hems.hemsinterface.controller.debug;

import com.hjk.init.hems.hemsinterface.common.ResultData;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController("integrationTokenTestController")
@RequestMapping("/api/token/test")
@ConditionalOnProperty(name = "api-token.enabled", havingValue = "true")
public class TokenTestController {
    /** 查询请求头中当前 token 的到期时间，不刷新有效期。 */
    @GetMapping("/expiry")
    public ResultData<Map<String, Object>> expiry(JwtAuthenticationToken authentication) {
        Instant expiresAt = authentication.getToken().getExpiresAt();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("client_id", authentication.getName());
        data.put("never_expire", expiresAt == null);
        data.put("expires_at", expiresAt == null ? null : DateTimeFormatter.ISO_OFFSET_DATE_TIME
                .format(expiresAt.atZone(ZoneId.of("Asia/Shanghai"))));
        data.put("remaining_seconds", expiresAt == null ? -1L
                : Math.max(0L, expiresAt.getEpochSecond() - Instant.now().getEpochSecond()));
        return new ResultData<>(data);
    }

    @GetMapping("/hl")
    @PreAuthorize("hasAuthority('hl')")
    public ResultData<Map<String, Object>> mainExam(Authentication authentication) {
        return currentClient(authentication);
    }

    @GetMapping("/third-party")
    @PreAuthorize("hasAuthority('tr')")
    public ResultData<Map<String, Object>> thirdParty(Authentication authentication) {
        return currentClient(authentication);
    }

    private ResultData<Map<String, Object>> currentClient(Authentication authentication) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("client_id", authentication.getName());
        data.put("permissions", authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).sorted().collect(Collectors.toList()));
        return new ResultData<>(data);
    }
}
