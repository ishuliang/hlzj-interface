package com.hjk.init.hems.hemsinterface.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientDepart;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientFeeItem;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 按分科/收费项小结拼装综述。
 * 按行过滤「正常描述」：同一小结中异常行保留、正常描述行剔除。
 */
public final class SummaryReviewUtil {

    private static final List<String> EXCLUDE_KEYWORDS = Arrays.asList(
            "目前未见明显异常",
            "未见明显异常回声",
            "腔内未见明显异常回声",
            "未见明显诊断性异常",
            "未见明显器质性病变",
            "未见明显活动性病变",
            "未见明显骨质异常",
            "未见明显肿大淋巴结",
            "本次检查结果在正常范围内",
            "正常范围心电图",
            "大致正常心电图",
            "正常心电图",
            "正常范围内",
            "正常范围",
            "检测未见异常",
            "OCT未见异常",
            "未见异常肿块",
            "未见明显异常",
            "未见异常",
            "骨密度正常",
            "骨量正常",
            "大致正常",
            "基本正常",
            "无异常",
            "阴性",
            "正常",
            "。无。无",
            "无。无",
            "无",
            "体检者放弃此项目检查",
            "放弃此项目检查",
            "放弃此项检查",
            "放弃检查",
            "患者拒查",
            "拒查",
            "放弃"
    );

    /** 仅标点/空白的行（如单独的分号）直接丢弃 */
    private static final Pattern ONLY_PUNCT_PATTERN = Pattern.compile("^[\\s；;。．.、,，]+$");

    private SummaryReviewUtil() {
    }

    /**
     * 按收费项小结拼装综述。
     * 每个收费项先按行过滤正常描述；过滤后为空或 FeeItemName 为空则跳过。
     * 格式：收费项名：小结，收费项之间空一行。
     */
    public static String buildFromFeeItemSummaries(List<VocaPatientFeeItem> feeItemList) {
        if (CollUtil.isEmpty(feeItemList)) {
            return "";
        }
        List<String> parts = new ArrayList<>();
        Set<String> emittedLines = new LinkedHashSet<>();
        for (VocaPatientFeeItem feeItem : feeItemList) {
            if (feeItem == null) {
                continue;
            }
            String feeItemName = StrUtil.trim(feeItem.getFeeItemName());
            if (StrUtil.isBlank(feeItemName)) {
                continue;
            }
            String summary = deduplicateLines(removeNormalDescriptionLines(normalizeSummary(feeItem.getSummary())), emittedLines);
            if (StrUtil.isBlank(summary)) {
                continue;
            }
            parts.add(feeItemName + "：" + summary);
        }
        return String.join("\n\n", parts);
    }

    /**
     * 按科室小结拼装综述（历史逻辑保留）。
     * 按行过滤「正常描述」关键词；过滤后为空的科室不输出。
     * 格式：科室名：小结，科室之间空一行。
     */
    public static String buildFromDepartSummaries(List<VocaPatientDepart> departList) {
        if (CollUtil.isEmpty(departList)) {
            return "";
        }
        List<String> parts = new ArrayList<>();
        for (VocaPatientDepart depart : departList) {
            if (depart == null) {
                continue;
            }
            String summary = removeNormalDescriptionLines(normalizeSummary(depart.getSummary()));
            if (StrUtil.isBlank(summary)) {
                continue;
            }
            String departName = StrUtil.nullToEmpty(depart.getDepartName());
            parts.add(departName + "：" + summary);
        }
        return String.join("\n\n", parts);
    }

    /**
     * 按行过滤正常描述。同一小结既有异常又有「未见明显异常」时，只去掉正常行。
     */
    static String removeNormalDescriptionLines(String summary) {
        if (StrUtil.isBlank(summary)) {
            return "";
        }
        String[] lines = summary.split("\n");
        List<String> kept = new ArrayList<>();
        for (String rawLine : lines) {
            String line = StrUtil.trim(rawLine);
            if (StrUtil.isBlank(line) || ONLY_PUNCT_PATTERN.matcher(line).matches()) {
                continue;
            }
            String filteredLine = filterNormalDescriptionParts(line);
            if (StrUtil.isNotBlank(filteredLine)) {
                kept.add(filteredLine);
            }
        }
        return String.join("\n", kept);
    }

    private static String filterNormalDescriptionParts(String line) {
        String checkLine = line.replaceAll("[；;]+$", "").trim();
        if (StrUtil.isBlank(checkLine) || ONLY_PUNCT_PATTERN.matcher(checkLine).matches()) {
            return "";
        }
        if (!containsSeparator(checkLine)) {
            return containsExcludeKeyword(checkLine) ? "" : line;
        }

        String[] parts = checkLine.split("[；;]+");
        List<String> keptParts = new ArrayList<>();
        for (String rawPart : parts) {
            String part = StrUtil.trim(rawPart);
            if (StrUtil.isBlank(part) || ONLY_PUNCT_PATTERN.matcher(part).matches()) {
                continue;
            }
            if (containsExcludeKeyword(part)) {
                continue;
            }
            keptParts.add(part);
        }
        return String.join("；", keptParts);
    }

    private static boolean containsSeparator(String text) {
        return text != null && (text.contains("；") || text.contains(";"));
    }

    private static boolean containsExcludeKeyword(String text) {
        return EXCLUDE_KEYWORDS.stream().anyMatch(text::contains);
    }

    private static String deduplicateLines(String summary, Set<String> emittedLines) {
        if (StrUtil.isBlank(summary)) {
            return "";
        }
        List<String> kept = new ArrayList<>();
        String[] lines = summary.split("\n");
        for (String rawLine : lines) {
            String line = StrUtil.trim(rawLine);
            if (StrUtil.isBlank(line)) {
                continue;
            }
            if (emittedLines.add(line)) {
                kept.add(line);
            }
        }
        return String.join("\n", kept);
    }

    private static String normalizeSummary(String summary) {
        if (summary == null) {
            return "";
        }
        return summary
                .replaceAll("(?i)<br\\s*/?>", "\n")
                .replace("\r\n", "\n")
                .trim();
    }
}
