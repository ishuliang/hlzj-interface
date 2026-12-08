package com.hjk.init.hems.hemsinterface.util.integration;

public final class SecurityChecks {
    private SecurityChecks() {
    }

    public static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(message);
        }
    }
}
