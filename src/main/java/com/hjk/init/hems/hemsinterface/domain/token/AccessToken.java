package com.hjk.init.hems.hemsinterface.domain.token;

import com.hjk.init.hems.hemsinterface.util.integration.SecurityChecks;

public final class AccessToken {
    public static final long NEVER_EXPIRES_AT_MILLIS = Long.MAX_VALUE;
    public final String value;
    public final String type;
    public final long expiresAtMillis;

    public AccessToken(String value, String type, long expiresAtMillis) {
        SecurityChecks.require(value != null && value.matches("[A-Za-z0-9._~+/-]+=*")
                && "Bearer".equals(type), "目标系统返回了无效 Token");
        this.value = value;
        this.type = type;
        this.expiresAtMillis = expiresAtMillis;
    }
}
