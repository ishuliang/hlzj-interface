package com.hjk.init.hems.hemsinterface.exceptions;

import java.util.LinkedHashMap;
import java.util.Map;

/** Token 签发和出站 Token 获取失败。 */
public class TokenException extends RuntimeException {
    private final int status;
    private final String code;

    public TokenException(int status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public int getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }

    public Map<String, String> body() {
        Map<String, String> result = new LinkedHashMap<>();
        result.put("code", code);
        result.put("message", getMessage());
        return result;
    }

    public static TokenException unauthorized() {
        return new TokenException(401, "UNAUTHORIZED", "访问令牌无效或已过期");
    }

    public static TokenException unavailable() {
        return new TokenException(503, "SECURITY_SERVICE_UNAVAILABLE", "安全服务暂不可用");
    }
}
