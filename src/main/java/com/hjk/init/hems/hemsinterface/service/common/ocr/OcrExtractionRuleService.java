package com.hjk.init.hems.hemsinterface.service.common.ocr;

import com.alibaba.fastjson.JSON;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrExtractionRule;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrExtractionRuleMatchItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.regex.Pattern;

@Service("ocrExtractionRuleService")
public class OcrExtractionRuleService {

    private static final Logger log = LoggerFactory.getLogger(OcrExtractionRuleService.class);
    private static final Pattern RULE_VERSION_PATTERN = Pattern.compile("^[a-z0-9][a-z0-9-]*-\\d{8}$");
    private static final String OMITTED_SYMBOLS_REGEX = "[\\s\\u3000()（）\\[\\]【】《》_\\-－—–]+";
    private static final String BRCA_EXPANDED_FEE_ITEM = "brca1和brca2基因检测拓展";
    private final ConcurrentMap<String, List<OcrExtractionRule>> ruleCache = new ConcurrentHashMap<>();

    public List<OcrExtractionRule> loadRules(String ruleVersion) {
        return copyRules(loadCachedRules(ruleVersion));
    }

    private List<OcrExtractionRule> loadCachedRules(String ruleVersion) {
        String normalizedRuleVersion = normalizeRuleVersion(ruleVersion);
        if (normalizedRuleVersion == null) {
            return Collections.emptyList();
        }
        return ruleCache.computeIfAbsent(normalizedRuleVersion, new java.util.function.Function<String, List<OcrExtractionRule>>() {
            @Override
            public List<OcrExtractionRule> apply(String cacheKey) {
                return loadRulesFromResource(buildResourcePath(cacheKey));
            }
        });
    }

    private List<OcrExtractionRule> loadRulesFromResource(String resourcePath) {
        ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
        if (classLoader == null) {
            classLoader = OcrExtractionRuleService.class.getClassLoader();
        }

        try (InputStream inputStream = classLoader.getResourceAsStream(resourcePath)) {
            if (inputStream == null) {
                log.warn("OCR rule file not found, resource={}", resourcePath);
                return Collections.emptyList();
            }
            String json = readUtf8(inputStream);
            List<OcrExtractionRule> rules = JSON.parseArray(json, OcrExtractionRule.class);
            if (rules == null || rules.isEmpty()) {
                return Collections.emptyList();
            }
            return Collections.unmodifiableList(new ArrayList<>(rules));
        } catch (Exception e) {
            log.warn("Failed to load OCR rules, resource={}, reason={}", resourcePath, e.getClass().getSimpleName());
            return Collections.emptyList();
        }
    }

    public List<OcrExtractionRule> findCandidates(String deptName,
                                                  String feeItemName,
                                                  String examItemName,
                                                  String imageUrl,
                                                  String ruleVersion) {
        List<OcrExtractionRule> rules = loadCachedRules(ruleVersion);
        if (rules.isEmpty()) {
            return Collections.emptyList();
        }

        String normalizedDeptName = normalize(deptName);
        String normalizedFeeItemName = normalize(feeItemName);
        String normalizedExamItemName = normalize(examItemName);

        // imageUrl is kept in the signature for caller trace context; rule matching is driven by configured business names.
        List<OcrExtractionRule> candidates = new ArrayList<>();
        for (OcrExtractionRule rule : rules) {
            if (!matchesAnyItem(rule, normalizedDeptName, normalizedFeeItemName, normalizedExamItemName)) {
                continue;
            }
            candidates.add(copyRule(rule));
        }
        return candidates;
    }

    private boolean matchesAnyItem(OcrExtractionRule rule,
                                   String deptName,
                                   String feeItemName,
                                   String examItemName) {
        List<OcrExtractionRuleMatchItem> matchItems = rule.getMatchItems();
        if (matchItems == null || matchItems.isEmpty()) {
            return false;
        }
        for (OcrExtractionRuleMatchItem matchItem : matchItems) {
            boolean deptMatched = matchesConfiguredValue(matchItem.getDeptName(), deptName);
            boolean feeMatched = matchesConfiguredValue(matchItem.getFeeItemName(), feeItemName);
            if (!deptMatched || !feeMatched) {
                log.debug("OCR rule match failed for ruleExamName ={} deptName={}, feeItemName={}, examItemName={}. Rule match item: {}",
                        rule.getExamItemName(),deptName, feeItemName, examItemName, matchItem);
                continue;
            }
            if (matchesConfiguredValue(matchItem.getExamItemName(), examItemName)
                    || shouldBypassExamItemNameForBrca(matchItem.getFeeItemName(), feeItemName)) {
                return true;
            }
        }
        return false;
    }

    private boolean shouldBypassExamItemNameForBrca(String configuredFeeItemName, String inputFeeItemName) {
        return BRCA_EXPANDED_FEE_ITEM.equals(normalize(configuredFeeItemName))
                && BRCA_EXPANDED_FEE_ITEM.equals(inputFeeItemName);
    }

    private boolean matchesConfiguredValue(String configuredValue, String inputValue) {
        String normalizedConfiguredValue = normalize(configuredValue);
        return normalizedConfiguredValue.length() > 0
                && inputValue.length() > 0
                && normalizedConfiguredValue.equals(inputValue);
    }

    private String buildResourcePath(String ruleVersion) {
        String normalizedRuleVersion = normalizeRuleVersion(ruleVersion);
        if (normalizedRuleVersion == null) {
            return null;
        }

        // The version suffix is retained for traceability; rule files are loaded by hospital prefix.
        int versionSeparator = normalizedRuleVersion.lastIndexOf('-');
        String hospitalPrefix = normalizedRuleVersion.substring(0, versionSeparator);
        return "ocr/" + hospitalPrefix + "-ocr-rules.json";
    }

    private String normalizeRuleVersion(String ruleVersion) {
        String normalizedRuleVersion = ruleVersion == null
                ? ""
                : ruleVersion.toLowerCase(Locale.ROOT).replaceAll("[\\s\\u3000]+", "");
        return RULE_VERSION_PATTERN.matcher(normalizedRuleVersion).matches() ? normalizedRuleVersion : null;
    }

    private String normalize(String value) {
        if (value == null) {
            return "";
        }
        String halfWidthValue = Normalizer.normalize(value, Normalizer.Form.NFKC);
        return halfWidthValue.toLowerCase(Locale.ROOT)
                .replaceAll(OMITTED_SYMBOLS_REGEX, "");
    }

    private List<OcrExtractionRule> copyRules(List<OcrExtractionRule> rules) {
        if (rules.isEmpty()) {
            return Collections.emptyList();
        }
        List<OcrExtractionRule> copiedRules = new ArrayList<>(rules.size());
        for (OcrExtractionRule rule : rules) {
            copiedRules.add(copyRule(rule));
        }
        return copiedRules;
    }

    private OcrExtractionRule copyRule(OcrExtractionRule source) {
        OcrExtractionRule target = new OcrExtractionRule();
        target.setMatchItems(copyMatchItems(source.getMatchItems()));
        target.setImageName(source.getImageName());
        target.setExamItemName(source.getExamItemName());
        target.setCategory(source.getCategory());
        target.setSummaryText(source.getSummaryText());
        target.setResultText(source.getResultText());
        target.setExpectedResult(source.getExpectedResult());
        target.setUnit(source.getUnit());
        target.setReferenceRange(source.getReferenceRange());
        return target;
    }

    private List<OcrExtractionRuleMatchItem> copyMatchItems(List<OcrExtractionRuleMatchItem> sourceItems) {
        if (sourceItems == null || sourceItems.isEmpty()) {
            return Collections.emptyList();
        }
        List<OcrExtractionRuleMatchItem> copiedItems = new ArrayList<>(sourceItems.size());
        for (OcrExtractionRuleMatchItem sourceItem : sourceItems) {
            OcrExtractionRuleMatchItem copiedItem = new OcrExtractionRuleMatchItem();
            copiedItem.setDeptName(sourceItem.getDeptName());
            copiedItem.setFeeItemName(sourceItem.getFeeItemName());
            copiedItem.setExamItemName(sourceItem.getExamItemName());
            copiedItems.add(copiedItem);
        }
        return copiedItems;
    }

    private String readUtf8(InputStream inputStream) throws IOException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int read;
        while ((read = inputStream.read(buffer)) != -1) {
            outputStream.write(buffer, 0, read);
        }
        return new String(outputStream.toByteArray(), StandardCharsets.UTF_8);
    }
}
