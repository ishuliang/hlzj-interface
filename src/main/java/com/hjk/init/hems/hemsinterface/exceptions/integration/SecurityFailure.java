package com.hjk.init.hems.hemsinterface.exceptions.integration;

import java.util.LinkedHashMap;
import java.util.Map;

public class SecurityFailure extends RuntimeException {
    private final int status;
    private final String code;

    public SecurityFailure(int status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public int getStatus() {
        return status;
    }

    public Map<String, String> body() {
        Map<String, String> result = new LinkedHashMap<>();
        result.put("code", code);
        result.put("message", getMessage());
        return result;
    }

    public static SecurityFailure crypto() {
        return new SecurityFailure(400, "CRYPTO_ERROR", "加密报文校验失败");
    }

    public static SecurityFailure unavailable() {
        return new SecurityFailure(503, "SECURITY_SERVICE_UNAVAILABLE", "安全服务暂不可用");
    }

    public static SecurityFailure unauthorized() {
        return new SecurityFailure(401, "UNAUTHORIZED", "访问令牌无效或已过期");
    }

    public static SecurityFailure tooLarge() {
        return new SecurityFailure(413, "PAYLOAD_TOO_LARGE", "报文超过大小限制");
    }
}
