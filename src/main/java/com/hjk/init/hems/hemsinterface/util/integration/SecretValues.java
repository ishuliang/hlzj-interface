package com.hjk.init.hems.hemsinterface.util.integration;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public final class SecretValues {
    private SecretValues() {
    }

    /**
     * 判断必要不为空，报错
     * @param value 密钥
     * @return 密钥
     */
    public static String require(String value) {
        SecurityChecks.require(value != null && !value.trim().isEmpty(), "密钥配置不能为空");
        return value;
    }

    public static byte[] hex(String value) {
        SecurityChecks.require(value != null && value.matches("[0-9a-fA-F]{32}"), "SM4 密钥必须为 32 位 Hex");
        byte[] result = new byte[16];
        for (int index = 0; index < result.length; index++) {
            result[index] = (byte) Integer.parseInt(value.substring(index * 2, index * 2 + 2), 16);
        }
        return result;
    }

    public static String fingerprint(byte[] value) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(value);
            StringBuilder result = new StringBuilder();
            for (byte element : hash) {
                result.append(String.format("%02x", element & 255));
            }
            return result.toString();
        } catch (NoSuchAlgorithmException failure) {
            throw new IllegalStateException("SHA-256 不可用", failure);
        }
    }

    public static byte[] utf8(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }
}
