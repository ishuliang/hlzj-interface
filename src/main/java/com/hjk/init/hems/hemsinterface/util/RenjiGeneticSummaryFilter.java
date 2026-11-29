package com.hjk.init.hems.hemsinterface.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientExamItem;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientFeeItem;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 仁济卫宁综述基因检测过滤规则。
 */
@Slf4j
public final class RenjiGeneticSummaryFilter {

    private static final String RENJI_APOE_FEE_ITEM = "人类ApoE基因检测";
    private static final String RENJI_MTHFR_FEE_ITEM = "人类MTHFR基因检测";
    private static final String RENJI_APOE2_EXAM_ITEM = "ApoE2 (526 C>T)";
    private static final String RENJI_APOE4_EXAM_ITEM = "ApoE4 (388 T>C)";
    private static final String RENJI_APOE_GENOTYPE_EXAM_ITEM = "ApoE基因型";
    private static final String RENJI_MTHFR_EXAM_ITEM = "MTHFR (677C>T)";
    private static final Set<String> RENJI_APOE_GENOTYPE_EXCLUDED_RESULTS = new HashSet<>(Arrays.asList("E2/E2", "E2/E3", "E3/E3"));
    private static final Pattern RENJI_SUMMARY_SEGMENT_PATTERN = Pattern.compile("\\(\\d+\\).*?(?=\\(\\d+\\)|$)");

    private RenjiGeneticSummaryFilter() {
    }

    public static List<VocaPatientFeeItem> filter(List<VocaPatientFeeItem> feeItemList, List<VocaPatientExamItem> examItems) {
        if (CollUtil.isEmpty(feeItemList) || CollUtil.isEmpty(examItems)) {
            return feeItemList;
        }
        Map<String, String> examValueMap = examItems.stream()
                .filter(item -> StrUtil.isNotBlank(item.getExamItemName()))
                .collect(Collectors.toMap(
                        item -> StrUtil.trim(item.getExamItemName()),
                        item -> StrUtil.nullToEmpty(item.getExamItemValue()),
                        (oldValue, newValue) -> oldValue
                ));

        return feeItemList.stream()
                .map(feeItem -> filterFeeItemSummary(feeItem, examValueMap))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    private static VocaPatientFeeItem filterFeeItemSummary(VocaPatientFeeItem feeItem, Map<String, String> examValueMap) {
        if (feeItem == null || StrUtil.isBlank(feeItem.getFeeItemName())) {
            return feeItem;
        }
        String feeItemName = StrUtil.trim(feeItem.getFeeItemName());
        if (RENJI_MTHFR_FEE_ITEM.equals(feeItemName)
                && "CC".equals(normalizeGeneResult(examValueMap.get(RENJI_MTHFR_EXAM_ITEM)))) {
            log.info("仁济卫宁综述过滤收费项小结，收费项={}，检查项={}，结果={}",
                    feeItemName, RENJI_MTHFR_EXAM_ITEM, examValueMap.get(RENJI_MTHFR_EXAM_ITEM));
            return null;
        }
        if (!RENJI_APOE_FEE_ITEM.equals(feeItemName)) {
            return feeItem;
        }

        String filteredSummary = filterApoeSummary(feeItem.getSummary(), examValueMap);
        if (StrUtil.equals(filteredSummary, feeItem.getSummary())) {
            return feeItem;
        }
        if (StrUtil.isBlank(filteredSummary)) {
            log.info("仁济卫宁综述过滤收费项小结，收费项={}，原因=ApoE排除项过滤后为空", feeItemName);
            return null;
        }
        feeItem.setSummary(filteredSummary);
        return feeItem;
    }

    private static String filterApoeSummary(String summary, Map<String, String> examValueMap) {
        if (StrUtil.isBlank(summary)) {
            return summary;
        }
        boolean excludeApoeGenotype = RENJI_APOE_GENOTYPE_EXCLUDED_RESULTS.contains(
                normalizeApoeGenotypeResult(examValueMap.get(RENJI_APOE_GENOTYPE_EXAM_ITEM)));
        Matcher matcher = RENJI_SUMMARY_SEGMENT_PATTERN.matcher(summary);
        StringBuffer filtered = new StringBuffer();
        boolean matchedSegment = false;
        while (matcher.find()) {
            matchedSegment = true;
            String segment = matcher.group();
            if (shouldExcludeApoeSegment(segment, excludeApoeGenotype)) {
                log.info("仁济卫宁综述过滤ApoE小结片段，segment={}", segment);
                matcher.appendReplacement(filtered, "");
            } else {
                matcher.appendReplacement(filtered, Matcher.quoteReplacement(segment));
            }
        }
        matcher.appendTail(filtered);
        if (!matchedSegment) {
            return shouldExcludeWholeApoeSummary(summary, excludeApoeGenotype) ? "" : summary;
        }
        return filtered.toString().replaceAll("\\s+", " ").trim();
    }

    private static boolean shouldExcludeApoeSegment(String segment, boolean excludeApoeGenotype) {
        if (StrUtil.isBlank(segment)) {
            return false;
        }
        if (segment.contains(RENJI_APOE2_EXAM_ITEM) || segment.contains(RENJI_APOE4_EXAM_ITEM)) {
            return true;
        }
        return excludeApoeGenotype && segment.contains(RENJI_APOE_GENOTYPE_EXAM_ITEM);
    }

    private static boolean shouldExcludeWholeApoeSummary(String summary, boolean excludeApoeGenotype) {
        if (summary.contains(RENJI_APOE2_EXAM_ITEM) || summary.contains(RENJI_APOE4_EXAM_ITEM)) {
            return true;
        }
        return excludeApoeGenotype && summary.contains(RENJI_APOE_GENOTYPE_EXAM_ITEM);
    }

    private static String normalizeGeneResult(String result) {
        if (StrUtil.isBlank(result)) {
            return "";
        }
        return StrUtil.trim(result)
                .replace("型", "")
                .replace("/", "")
                .replace(" ", "")
                .toUpperCase(Locale.ROOT);
    }

    private static String normalizeApoeGenotypeResult(String result) {
        if (StrUtil.isBlank(result)) {
            return "";
        }
        return StrUtil.trim(result)
                .replaceAll("\\s*/\\s*", "/")
                .replace(" ", "")
                .toUpperCase(Locale.ROOT);
    }
}
