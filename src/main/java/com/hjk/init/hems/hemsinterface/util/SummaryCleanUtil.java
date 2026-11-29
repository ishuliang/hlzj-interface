package com.hjk.init.hems.hemsinterface.util;

import cn.hutool.core.util.StrUtil;

public class SummaryCleanUtil {
    public static String clean(String summary) {
        if (StrUtil.isBlank(summary)) {
            return summary;
        }
        String cleaned = summary;
        // 去除开头的句号
        while (cleaned.startsWith("。")) {
            cleaned = cleaned.substring(1);
        }
        // 替换连续的句号为单个句号
        cleaned = cleaned.replaceAll("。。+", "。");
        // 如果结尾是分号，替换为句号
        if (cleaned.endsWith(";") || cleaned.endsWith("；")) {
            cleaned = cleaned.substring(0, cleaned.length() - 1) + "。";
        }
        return cleaned;
    }
}
