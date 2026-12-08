package com.hjk.init.hems.hemsinterface.service.common.ocr;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 对科室小结做低风险格式清洗，不改动语义和句子顺序。
 */
public final class SummarySanitizer {

    private static final Pattern LEADING_PUNCTUATION = Pattern.compile("^[\\s。；，、]+");
    private static final Pattern MULTI_SPACE = Pattern.compile("[\\t\\x0B\\f\\r ]+");
    private static final Pattern MULTI_NEWLINE = Pattern.compile("\\n{2,}");
    private static final Pattern GENERIC_NORMAL_PREFIX =
            Pattern.compile("^(?:(?:无|未见明显异常)\\s*[。；\\n]+)+(.+)$");

    private SummarySanitizer() {
    }

    public static String sanitize(String summary) {
        if (summary == null) {
            return null;
        }

        String sanitized = normalizeWhitespace(summary);
        sanitized = trimLeadingPunctuation(sanitized);
        sanitized = normalizePunctuation(sanitized);
        sanitized = removeGenericNormalPrefix(sanitized);
        sanitized = deduplicateSentences(sanitized);
        sanitized = normalizePunctuation(sanitized);
        sanitized = trimLeadingPunctuation(sanitized);
        return sanitized.trim();
    }

    private static String normalizeWhitespace(String text) {
        String normalized = text.replace("\r\n", "\n").replace('\r', '\n');
        normalized = MULTI_SPACE.matcher(normalized).replaceAll(" ");
        normalized = normalized.replaceAll(" *\n *", "\n");
        return MULTI_NEWLINE.matcher(normalized).replaceAll("\n");
    }

    private static String trimLeadingPunctuation(String text) {
        return LEADING_PUNCTUATION.matcher(text).replaceFirst("");
    }

    private static String normalizePunctuation(String text) {
        String normalized = text;
        normalized = normalized.replaceAll("[。]{2,}", "。");
        normalized = normalized.replaceAll("(?:；|;|\\.)。", "。");
        normalized = normalized.replaceAll("。(?=\\n)", "");
        return normalized;
    }

    private static String removeGenericNormalPrefix(String text) {
        java.util.regex.Matcher matcher = GENERIC_NORMAL_PREFIX.matcher(text);
        if (!matcher.matches()) {
            return text;
        }
        String remainder = matcher.group(1).trim();
        if (isBlank(remainder)) {
            return text;
        }
        if (startsWithMeaningfulConclusion(remainder)) {
            return remainder;
        }
        return text;
    }

    private static boolean startsWithMeaningfulConclusion(String text) {
        if ("无".equals(text) || "未见明显异常".equals(text)) {
            return false;
        }
        return true;
    }

    private static String deduplicateSentences(String text) {
        List<String> segments = splitSegments(text);
        StringBuilder builder = new StringBuilder();
        Set<String> seen = new LinkedHashSet<String>();
        for (String segment : segments) {
            if ("\n".equals(segment)) {
                if (builder.length() > 0 && builder.charAt(builder.length() - 1) != '\n') {
                    builder.append('\n');
                }
                continue;
            }
            String normalized = normalizeSegment(segment);
            if (normalized.isEmpty()) {
                continue;
            }
            if (seen.add(normalized)) {
                builder.append(segment);
            }
        }
        return builder.toString();
    }

    private static List<String> splitSegments(String text) {
        List<String> segments = new ArrayList<String>();
        StringBuilder current = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            current.append(ch);
            if (ch == '\n' || ch == '。' || ch == '；' || ch == ';') {
                segments.add(current.toString());
                current.setLength(0);
            }
        }
        if (current.length() > 0) {
            segments.add(current.toString());
        }
        return segments;
    }

    private static String normalizeSegment(String segment) {
        String normalized = segment.replaceAll("[\\s。；，、,;]+", "").trim();
        if ("体检者放弃此项目检查".equals(normalized)) {
            return normalized;
        }
        return normalized;
    }

    private static boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }
}
