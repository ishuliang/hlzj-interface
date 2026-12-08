package com.hjk.init.hems.hemsinterface.service.common.ocr;

import com.hjk.init.hems.hemsinterface.domain.bo.DeptInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ExamItemInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.FeeItemInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrExamItemResult;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrExtractionRule;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrModelResult;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrSummaryMerge;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
public class OcrResultMerger {

    private static final double MIN_CONFIDENCE = 0.75D;
    private static final String SEPARATOR = "；";
    private static final String[] GI_PATHOLOGY_LABELS = {"胃窦", "胃体", "胃角"};
    private static final String[] GI_PREFIX_BOUNDARY_LABELS = {"胃窦", "胃体", "胃角", "无痛胃肠镜诊断"};

    @Resource
    private OcrDerivedExamItemRuleService derivedExamItemRuleService = new OcrDerivedExamItemRuleService();

    public boolean merge(DeptInfoRequest deptInfo, FeeItemInfoRequest feeItemInfo, OcrModelResult result) {
        if (deptInfo == null || feeItemInfo == null || result == null || !Boolean.TRUE.equals(result.getMatched())) {
            log.warn("OCR结果合并跳过，reason=INVALID_INPUT，deptPresent={}，feePresent={}，resultPresent={}，matched={}",
                    deptInfo != null, feeItemInfo != null, result != null, result == null ? null : result.getMatched());
            return false;
        }
        if (result.getConfidence() != null && result.getConfidence() < MIN_CONFIDENCE) {
            log.warn("OCR结果合并跳过，reason=LOW_CONFIDENCE，confidence={}，minConfidence={}",
                    result.getConfidence(), MIN_CONFIDENCE);
            return false;
        }

        log.info("OCR结果合并开始，deptName={}，feeItemName={}，modelExamItemCount={}，matchedRuleCount={}，summaryAction={}",
                deptInfo.getDeptName(), feeItemInfo.getFeeItemName(),
                result.getExamItems() == null ? 0 : result.getExamItems().size(),
                result.getMatchedRules() == null ? 0 : result.getMatchedRules().size(),
                result.getSummaryMerge() == null ? null : result.getSummaryMerge().getAction());
        boolean changed = mergeExamItems(feeItemInfo, result.getExamItems(), result.getMatchedRules());
        // 先写收费项小结，再同步结论到检查结果，最后由同科室收费项小结汇总科室小结。
        // 无痛胃肠镜：按报告类型分段合并，避免内镜 REPLACE 冲掉病理诊断。
        String summaryText = mergeSummary(feeItemInfo, result);
        boolean summaryChanged = !isBlank(summaryText);
        // 即使收费项小结已覆盖结论，仍尝试把结论同步到检查项结果。
        String examConclusionText = !isBlank(summaryText)
                ? summaryText
                : resolveConclusionText(result.getSummaryMerge());
        boolean examSummaryChanged = appendSummaryToExamItems(feeItemInfo, result, examConclusionText);
        boolean pathologyPrefixChanged = prependPainlessGastroscopyPathologyResults(feeItemInfo);
        boolean deptSummaryChanged = false;
        if (summaryChanged || pathologyPrefixChanged) {
            deptSummaryChanged = rebuildDeptSummaryFromFeeItems(deptInfo);
        }
        boolean merged = summaryChanged || changed || examSummaryChanged || pathologyPrefixChanged || deptSummaryChanged;
        log.info("OCR结果合并完成，deptName={}，feeItemName={}，examItemChanged={}，feeSummaryChanged={}，examSummaryChanged={}，pathologyPrefixChanged={}，deptSummaryChanged={}，changed={}",
                deptInfo.getDeptName(), feeItemInfo.getFeeItemName(), changed, summaryChanged,
                examSummaryChanged, pathologyPrefixChanged, deptSummaryChanged, merged);
        return merged;
    }

    private boolean mergeExamItems(FeeItemInfoRequest feeItemInfo, List<OcrExamItemResult> ocrItems,
                                   List<OcrExtractionRule> matchedRules) {
        if (ocrItems == null || ocrItems.isEmpty() || feeItemInfo.getExamItemInfos() == null) {
            return false;
        }

        // 模型可能额外返回非目标项，回填前用命中规则做最后一道白名单限制。
        Set<String> allowedExamItemNames = allowedExamItemNames(matchedRules);
        log.info("OCR结果合并检查项开始，feeItemName={}，ocrItemCount={}，allowedTargetCount={}，existingExamItemCount={}",
                feeItemInfo.getFeeItemName(), ocrItems.size(), allowedExamItemNames.size(), feeItemInfo.getExamItemInfos().size());
        boolean changed = false;
        for (OcrExamItemResult ocrItem : ocrItems) {
            if (ocrItem == null) {
                continue;
            }
            if (!allowedExamItemNames.isEmpty() && !allowedExamItemNames.contains(normalize(ocrItem.getExamItemName()))) {
                log.warn("OCR结果合并跳过规则外检查项，feeItemName={}，ocrExamItemName={}",
                        feeItemInfo.getFeeItemName(), ocrItem.getExamItemName());
                continue;
            }
            OcrDerivedExamItemRuleService.DerivedExamItem derivedExamItem =
                    derivedExamItemRuleService.resolve(feeItemInfo.getFeeItemName(), ocrItem.getExamItemName());
            ExamItemInfoRequest examItem = findExamItemByName(feeItemInfo.getExamItemInfos(), ocrItem);
            if (examItem == null && derivedExamItem != null) {
                examItem = createDerivedExamItem(derivedExamItem);
                feeItemInfo.getExamItemInfos().add(examItem);
                changed = true;
                log.info("OCR结果合并新增派生检查项，feeItemName={}，examItemName={}，examItemId={}",
                        feeItemInfo.getFeeItemName(), examItem.getExamItemName(), examItem.getExamItemId());
            }
            if (examItem == null && derivedExamItem == null) {
                examItem = findSingleFallbackExamItem(feeItemInfo.getExamItemInfos(), ocrItem);
            }
            if (examItem == null) {
                log.warn("OCR结果合并未找到BO检查项，feeItemName={}，ocrExamItemName={}",
                        feeItemInfo.getFeeItemName(), ocrItem.getExamItemName());
                continue;
            }
            String resultText = derivedExamItem != null
                    ? ocrItem.getResultValue()
                    : buildLabeledResult(ocrItem.getExamItemName(), ocrItem.getResultValue());
            boolean itemChanged = appendMissingValue(examItem, resultText);
            if (!isHemodynamicsFeeItem(feeItemInfo)) {
                itemChanged = appendMissingValue(examItem, ocrItem.getDiagnosisText()) || itemChanged;
            }
            itemChanged = fillIfBlank(examItem.getUnit(), ocrItem.getUnit(), examItem::setUnit) || itemChanged;
            itemChanged = fillIfBlank(examItem.getUnit(), derivedExamItem == null ? null : derivedExamItem.getUnit(), examItem::setUnit) || itemChanged;
            itemChanged = fillIfBlank(examItem.getRangeValue(), ocrItem.getReferenceRange(), examItem::setRangeValue) || itemChanged;
            changed = itemChanged || changed;
            if (itemChanged) {
                log.info("OCR结果合并检查项写入，feeItemName={}，examItemName={}，hasResultValue={}，hasDiagnosisText={}，hasUnit={}，hasReferenceRange={}",
                        feeItemInfo.getFeeItemName(), examItem.getExamItemName(), !isBlank(ocrItem.getResultValue()),
                        !isBlank(ocrItem.getDiagnosisText()), !isBlank(ocrItem.getUnit()), !isBlank(ocrItem.getReferenceRange()));
            }
        }
        return changed;
    }

    private Set<String> allowedExamItemNames(List<OcrExtractionRule> matchedRules) {
        Set<String> names = new HashSet<>();
        if (matchedRules == null || matchedRules.isEmpty()) {
            return names;
        }
        for (OcrExtractionRule rule : matchedRules) {
            if (rule == null || isBlank(rule.getExamItemName())) {
                continue;
            }
            names.add(normalize(rule.getExamItemName()));
        }
        return names;
    }

    private ExamItemInfoRequest findExamItem(List<ExamItemInfoRequest> examItems, OcrExamItemResult ocrItem) {
        ExamItemInfoRequest examItem = findExamItemByName(examItems, ocrItem);
        if (examItem != null) {
            return examItem;
        }
        return findSingleFallbackExamItem(examItems, ocrItem);
    }

    private ExamItemInfoRequest findExamItemByName(List<ExamItemInfoRequest> examItems, OcrExamItemResult ocrItem) {
        if (ocrItem == null || isBlank(ocrItem.getExamItemName())) {
            return null;
        }
        for (ExamItemInfoRequest examItem : examItems) {
            if (examItem != null && matchesName(examItem.getExamItemName(), ocrItem.getExamItemName())) {
                return examItem;
            }
        }
        return null;
    }

    private ExamItemInfoRequest findSingleFallbackExamItem(List<ExamItemInfoRequest> examItems, OcrExamItemResult ocrItem) {
        if (ocrItem == null || isBlank(ocrItem.getExamItemName()) || examItems == null || examItems.size() != 1) {
            return null;
        }
        return examItems.get(0);
    }

    private ExamItemInfoRequest createDerivedExamItem(OcrDerivedExamItemRuleService.DerivedExamItem derivedExamItem) {
        ExamItemInfoRequest examItem = new ExamItemInfoRequest();
        examItem.setExamItemId(derivedExamItem.getExamItemId());
        examItem.setExamItemName(derivedExamItem.getExamItemName());
        return examItem;
    }

    private boolean matchesName(String existingName, String ocrName) {
        String existing = normalize(existingName);
        String extracted = normalize(ocrName);
        return !existing.isEmpty()
                && !extracted.isEmpty()
                && (existing.equals(extracted) || existing.contains(extracted) || extracted.contains(existing));
    }

    private String buildLabeledResult(String examItemName, String resultValue) {
        if (isBlank(resultValue)) {
            return "";
        }
        if (isBlank(examItemName)) {
            return resultValue;
        }
        return examItemName + "：" + resultValue;
    }

    private boolean appendMissingValue(ExamItemInfoRequest examItem, String extractedText) {
        if (isBlank(extractedText) || covers(examItem.getExamItemValue(), extractedText)) {
            return false;
        }
        examItem.setExamItemValue(append(examItem.getExamItemValue(), extractedText));
        return true;
    }

    /**
     * 写入收费项小结，并返回本次应同步到检查结果的结论文本；无变更时返回 null。
     * 仅「无痛胃肠镜」走分段合并；其他收费项保持原有 KEEP/APPEND/REPLACE 语义。
     */
    private String mergeSummary(FeeItemInfoRequest feeItemInfo, OcrModelResult result) {
        if (feeItemInfo == null || result == null) {
            return null;
        }
        OcrSummaryMerge summaryMerge = result.getSummaryMerge();
        if (summaryMerge == null || isBlank(summaryMerge.getAction())) {
            return null;
        }
        if (isPainlessGastroscopyFeeItem(feeItemInfo)) {
            return mergeSummaryBySegment(feeItemInfo, result, summaryMerge);
        }
        if (isHemodynamicsFeeItem(feeItemInfo)) {
            return mergeHemodynamicsSummary(feeItemInfo, summaryMerge);
        }
        return mergeSummaryLegacy(feeItemInfo, summaryMerge);
    }

    private String mergeHemodynamicsSummary(FeeItemInfoRequest feeItemInfo, OcrSummaryMerge summaryMerge) {
        String action = summaryMerge.getAction().trim();
        if ("KEEP".equalsIgnoreCase(action)) {
            return null;
        }

        String incoming = resolveIncomingSummaryText(summaryMerge, action);
        String formattedIncoming = formatHemodynamicsSummary(incoming);
        if (isBlank(formattedIncoming)) {
            return null;
        }

        if ("APPEND".equalsIgnoreCase(action)) {
            if (covers(feeItemInfo.getSummary(), formattedIncoming)) {
                return null;
            }
            String sanitizedSummary = SummarySanitizer.sanitize(append(feeItemInfo.getSummary(), formattedIncoming));
            if (isBlank(sanitizedSummary) || sameText(feeItemInfo.getSummary(), sanitizedSummary)) {
                return null;
            }
            feeItemInfo.setSummary(sanitizedSummary);
            log.info("OCR结果合并血液动力学收费项小结追加，feeItemName={}", feeItemInfo.getFeeItemName());
            return formattedIncoming;
        }

        if ("REPLACE".equalsIgnoreCase(action)) {
            String sanitizedSummary = SummarySanitizer.sanitize(formattedIncoming);
            if (isBlank(sanitizedSummary) || sameText(feeItemInfo.getSummary(), sanitizedSummary)) {
                return null;
            }
            feeItemInfo.setSummary(sanitizedSummary);
            log.info("OCR结果合并血液动力学收费项小结替换，feeItemName={}", feeItemInfo.getFeeItemName());
            return sanitizedSummary;
        }

        return null;
    }

    private String formatHemodynamicsSummary(String summaryText) {
        if (isBlank(summaryText)) {
            return null;
        }

        String bapwvConclusion = null;
        String abiConclusion = null;
        String[] parts = summaryText.replace('\r', '；').replace('\n', '；').split("[；;]+");
        for (String part : parts) {
            if (isBlank(part)) {
                continue;
            }
            String text = stripHemodynamicsLabel(part.trim());
            if (normalize(text).isEmpty()) {
                continue;
            }
            if (bapwvConclusion == null && isBapwvConclusion(part, text)) {
                bapwvConclusion = text;
                continue;
            }
            if (abiConclusion == null && isAbiConclusion(part, text)) {
                abiConclusion = text;
            }
        }

        List<String> orderedParts = new ArrayList<>();
        if (!isBlank(bapwvConclusion)) {
            orderedParts.add("baPWV:" + bapwvConclusion);
        }
        if (!isBlank(abiConclusion)) {
            orderedParts.add("ABI:" + abiConclusion);
        }
        return orderedParts.isEmpty() ? null : String.join(SEPARATOR, orderedParts);
    }

    private String stripHemodynamicsLabel(String text) {
        if (isBlank(text)) {
            return text;
        }
        return text
                .replaceFirst("(?i)^\\s*baPWV\\s*[:：]\\s*", "")
                .replaceFirst("(?i)^\\s*ABI\\s*[:：]\\s*", "")
                .replaceFirst("^\\s*血管硬度\\s*[:：]\\s*", "")
                .replaceFirst("^\\s*下肢血管堵塞状况\\s*[:：]\\s*", "")
                .trim();
    }

    private boolean isBapwvConclusion(String originalText, String strippedText) {
        String original = normalize(originalText);
        String stripped = normalize(strippedText);
        return original.toLowerCase().contains("bapwv")
                || original.contains("血管硬度")
                || stripped.contains("健康")
                || stripped.contains("男性相比")
                || stripped.contains("女性相比")
                || stripped.contains("稍硬")
                || stripped.contains("标准范围内");
    }

    private boolean isAbiConclusion(String originalText, String strippedText) {
        String original = normalize(originalText);
        String stripped = normalize(strippedText);
        return original.toLowerCase().contains("abi")
                || original.contains("下肢血管堵塞")
                || stripped.contains("本次检查结果")
                || stripped.contains("正常范围内");
    }

    private String mergeSummaryLegacy(FeeItemInfoRequest feeItemInfo, OcrSummaryMerge summaryMerge) {
        String action = summaryMerge.getAction().trim();
        if ("KEEP".equalsIgnoreCase(action)) {
            return null;
        }
        if ("APPEND".equalsIgnoreCase(action)) {
            if (isBlank(summaryMerge.getAppendText()) || covers(feeItemInfo.getSummary(), summaryMerge.getAppendText())) {
                return null;
            }
            String sanitizedSummary = SummarySanitizer.sanitize(append(feeItemInfo.getSummary(), summaryMerge.getAppendText()));
            if (isBlank(sanitizedSummary) || sameText(feeItemInfo.getSummary(), sanitizedSummary)) {
                return null;
            }
            feeItemInfo.setSummary(sanitizedSummary);
            log.info("OCR结果合并收费项小结追加，feeItemName={}，appendTextPresent=true", feeItemInfo.getFeeItemName());
            return summaryMerge.getAppendText().trim();
        }
        if ("REPLACE".equalsIgnoreCase(action) && !isBlank(summaryMerge.getMergedSummary())) {
            String sanitizedSummary = SummarySanitizer.sanitize(summaryMerge.getMergedSummary());
            if (isBlank(sanitizedSummary) || sameText(feeItemInfo.getSummary(), sanitizedSummary)) {
                return null;
            }
            feeItemInfo.setSummary(sanitizedSummary);
            log.info("OCR结果合并收费项小结替换，feeItemName={}，mergedSummaryPresent=true", feeItemInfo.getFeeItemName());
            if (!isBlank(summaryMerge.getAppendText())) {
                return summaryMerge.getAppendText().trim();
            }
            return sanitizedSummary;
        }
        return null;
    }

    /**
     * 无痛胃肠镜专用：按内镜段/病理段更新，REPLACE 仅替换本段，不跨段覆盖。
     */
    private String mergeSummaryBySegment(FeeItemInfoRequest feeItemInfo, OcrModelResult result,
                                         OcrSummaryMerge summaryMerge) {
        String action = summaryMerge.getAction().trim();
        if ("KEEP".equalsIgnoreCase(action)) {
            return null;
        }

        String incoming = resolveIncomingSummaryText(summaryMerge, action);
        if (isBlank(incoming)) {
            return null;
        }

        SummarySegmentType segmentType = resolveSegmentType(result, incoming);
        SegmentedSummary segments = splitSummary(feeItemInfo.getSummary());
        // 模型若一次返回混写内容，先按句拆分再灌入对应段，避免内镜页把病理句带进内镜段。
        SegmentedSummary incomingSegments = splitSummary(incoming);
        String segmentIncoming = pickSegmentText(incomingSegments, segmentType, incoming);
        if (isBlank(segmentIncoming)) {
            return null;
        }

        String oldSegment = segments.get(segmentType);
        String newSegment = applySegmentAction(oldSegment, action, segmentIncoming);
        if (sameText(oldSegment, newSegment)) {
            // 本段无变化；若入站还带了另一段且当前缺失，仍补齐另一段。
            boolean sideFilled = fillMissingSideSegments(segments, incomingSegments, segmentType);
            if (!sideFilled) {
                return null;
            }
        } else {
            segments.set(segmentType, newSegment);
            fillMissingSideSegments(segments, incomingSegments, segmentType);
        }

        String rebuilt = SummarySanitizer.sanitize(segments.join());
        if (isBlank(rebuilt) || sameText(feeItemInfo.getSummary(), rebuilt)) {
            return null;
        }
        feeItemInfo.setSummary(rebuilt);
        log.info("OCR结果合并收费项小结分段更新，feeItemName={}，segmentType={}，action={}",
                feeItemInfo.getFeeItemName(), segmentType, action);
        if ("APPEND".equalsIgnoreCase(action)) {
            return segmentIncoming.trim();
        }
        if (!isBlank(summaryMerge.getAppendText())) {
            return summaryMerge.getAppendText().trim();
        }
        return segmentIncoming.trim();
    }

    private boolean isPainlessGastroscopyFeeItem(FeeItemInfoRequest feeItemInfo) {
        return "无痛胃肠镜".equals(normalize(feeItemInfo == null ? null : feeItemInfo.getFeeItemName()));
    }

    private boolean isHemodynamicsFeeItem(FeeItemInfoRequest feeItemInfo) {
        return "血液动力学监测新".equals(normalize(feeItemInfo == null ? null : feeItemInfo.getFeeItemName()));
    }

    private String resolveIncomingSummaryText(OcrSummaryMerge summaryMerge, String action) {
        if ("APPEND".equalsIgnoreCase(action)) {
            return summaryMerge.getAppendText();
        }
        if ("REPLACE".equalsIgnoreCase(action)) {
            if (!isBlank(summaryMerge.getMergedSummary())) {
                return summaryMerge.getMergedSummary();
            }
            return summaryMerge.getAppendText();
        }
        return null;
    }

    private SummarySegmentType resolveSegmentType(OcrModelResult result, String incoming) {
        if (result != null && result.getMatchedRules() != null) {
            for (OcrExtractionRule rule : result.getMatchedRules()) {
                if (rule == null) {
                    continue;
                }
                SummarySegmentType fromRule = classifySegmentHint(rule.getImageName(), rule.getExamItemName(), null);
                if (fromRule != SummarySegmentType.OTHER) {
                    return fromRule;
                }
            }
        }
        if (result != null && result.getExamItems() != null) {
            for (OcrExamItemResult examItem : result.getExamItems()) {
                if (examItem == null) {
                    continue;
                }
                SummarySegmentType fromExam = classifySegmentHint(null, examItem.getExamItemName(), null);
                if (fromExam != SummarySegmentType.OTHER) {
                    return fromExam;
                }
            }
        }
        return classifySegmentHint(null, null, incoming);
    }

    private SummarySegmentType classifySegmentHint(String imageName, String examItemName, String text) {
        String image = normalize(imageName);
        String exam = normalize(examItemName);
        String body = normalize(text);
        if (containsAny(image, "病理") || containsAny(exam, "胃窦", "胃体", "胃角")
                || containsAny(body, "病理诊断", "活检部位")) {
            return SummarySegmentType.PATHOLOGY;
        }
        if (containsAny(image, "电子内镜", "内镜")
                || containsAny(exam, "无痛胃肠镜诊断")
                || containsAny(body, "电子胃十二指肠镜", "电子结肠镜", "镜下诊断")) {
            return SummarySegmentType.ENDOSCOPY;
        }
        return SummarySegmentType.OTHER;
    }

    private SegmentedSummary splitSummary(String summary) {
        SegmentedSummary segmented = new SegmentedSummary();
        if (isBlank(summary)) {
            return segmented;
        }
        List<String> sentences = splitSummarySentences(summary);
        for (String sentence : sentences) {
            if (isBlank(sentence)) {
                continue;
            }
            SummarySegmentType type = classifySegmentHint(null, null, sentence);
            segmented.append(type, sentence.trim());
        }
        return segmented;
    }

    private List<String> splitSummarySentences(String summary) {
        List<String> sentences = new ArrayList<>();
        if (isBlank(summary)) {
            return sentences;
        }
        String normalized = summary.replace('\r', '\n');
        StringBuilder current = new StringBuilder();
        for (int i = 0; i < normalized.length(); i++) {
            char ch = normalized.charAt(i);
            if (ch == '\n' || ch == '；' || ch == ';') {
                if (current.length() > 0) {
                    sentences.add(current.toString().trim());
                    current.setLength(0);
                }
                continue;
            }
            current.append(ch);
        }
        if (current.length() > 0) {
            sentences.add(current.toString().trim());
        }
        return sentences;
    }

    private String pickSegmentText(SegmentedSummary incomingSegments, SummarySegmentType preferred, String fallback) {
        if (incomingSegments != null) {
            String preferredText = incomingSegments.get(preferred);
            if (!isBlank(preferredText)) {
                return preferredText;
            }
            // 入站只有单一类型时直接取该类型，避免 preferred 误判导致丢弃。
            int nonBlankCount = 0;
            SummarySegmentType onlyType = null;
            String onlyText = null;
            for (SummarySegmentType type : SummarySegmentType.values()) {
                String text = incomingSegments.get(type);
                if (!isBlank(text)) {
                    nonBlankCount++;
                    onlyType = type;
                    onlyText = text;
                }
            }
            if (nonBlankCount == 1) {
                return onlyText;
            }
            if (preferred == SummarySegmentType.OTHER && !isBlank(incomingSegments.other)) {
                return incomingSegments.other;
            }
        }
        return fallback;
    }

    private boolean fillMissingSideSegments(SegmentedSummary current, SegmentedSummary incoming,
                                            SummarySegmentType primaryType) {
        if (current == null || incoming == null) {
            return false;
        }
        boolean changed = false;
        for (SummarySegmentType type : SummarySegmentType.values()) {
            if (type == primaryType) {
                continue;
            }
            if (isBlank(current.get(type)) && !isBlank(incoming.get(type))) {
                current.set(type, incoming.get(type));
                changed = true;
            }
        }
        return changed;
    }

    private String applySegmentAction(String oldSegment, String action, String incoming) {
        if ("APPEND".equalsIgnoreCase(action)) {
            if (isBlank(incoming) || covers(oldSegment, incoming)) {
                return oldSegment;
            }
            return append(oldSegment, incoming.trim());
        }
        if ("REPLACE".equalsIgnoreCase(action)) {
            return isBlank(incoming) ? oldSegment : incoming.trim();
        }
        return oldSegment;
    }

    private boolean containsAny(String source, String... keywords) {
        if (isBlank(source) || keywords == null) {
            return false;
        }
        for (String keyword : keywords) {
            String needle = normalize(keyword);
            if (!needle.isEmpty() && source.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private enum SummarySegmentType {
        ENDOSCOPY,
        PATHOLOGY,
        OTHER
    }

    private static final class SegmentedSummary {
        private String endoscopy;
        private String pathology;
        private String other;

        private String get(SummarySegmentType type) {
            if (type == SummarySegmentType.ENDOSCOPY) {
                return endoscopy;
            }
            if (type == SummarySegmentType.PATHOLOGY) {
                return pathology;
            }
            return other;
        }

        private void set(SummarySegmentType type, String value) {
            if (type == SummarySegmentType.ENDOSCOPY) {
                endoscopy = value;
            } else if (type == SummarySegmentType.PATHOLOGY) {
                pathology = value;
            } else {
                other = value;
            }
        }

        private void append(SummarySegmentType type, String sentence) {
            String current = get(type);
            if (isBlank(current)) {
                set(type, sentence);
                return;
            }
            if (coversStatic(current, sentence)) {
                return;
            }
            set(type, current + "；" + sentence);
        }

        private String join() {
            List<String> parts = new ArrayList<>();
            appendJoinPart(parts, endoscopy);
            appendJoinPart(parts, pathology);
            appendJoinPart(parts, other);
            return String.join("；", parts);
        }

        private void appendJoinPart(List<String> parts, String value) {
            if (!isBlank(value)) {
                parts.add(value.trim());
            }
        }

        private static boolean isBlank(String text) {
            return text == null || text.trim().isEmpty();
        }

        private static boolean coversStatic(String currentValue, String extractedText) {
            String current = normalizeStatic(currentValue);
            String extracted = normalizeStatic(extractedText);
            return !current.isEmpty() && !extracted.isEmpty() && current.contains(extracted);
        }

        private static String normalizeStatic(String text) {
            if (text == null) {
                return "";
            }
            return text.replaceAll("[\\s，,。.;；：:、（）()【】\\[\\]{}<>《》\"“”'‘’!！?？]+", "").trim();
        }
    }

    /**
     * 将小结结论同步追加到命中的检查项结果，避免只写收费项小结。
     */
    private String resolveConclusionText(OcrSummaryMerge summaryMerge) {
        if (summaryMerge == null || isBlank(summaryMerge.getAction())
                || "KEEP".equalsIgnoreCase(summaryMerge.getAction().trim())) {
            return null;
        }
        if (!isBlank(summaryMerge.getAppendText())) {
            return summaryMerge.getAppendText().trim();
        }
        if (!isBlank(summaryMerge.getMergedSummary())) {
            return SummarySanitizer.sanitize(summaryMerge.getMergedSummary());
        }
        return null;
    }

    private boolean appendSummaryToExamItems(FeeItemInfoRequest feeItemInfo, OcrModelResult result, String summaryText) {
        if (isBlank(summaryText) || feeItemInfo == null || feeItemInfo.getExamItemInfos() == null
                || feeItemInfo.getExamItemInfos().isEmpty()) {
            return false;
        }

        List<ExamItemInfoRequest> targets = resolveSummaryTargetExamItems(feeItemInfo, result);
        if (targets.isEmpty()) {
            log.info("OCR结果合并小结同步检查项跳过，reason=NO_TARGET，feeItemName={}", feeItemInfo.getFeeItemName());
            return false;
        }

        boolean changed = false;
        for (ExamItemInfoRequest examItem : targets) {
            if (examItem == null) {
                continue;
            }
            boolean itemChanged = appendMissingValue(examItem, summaryText);
            if (itemChanged) {
                changed = true;
                log.info("OCR结果合并小结同步检查项，feeItemName={}，examItemName={}，summaryTextPresent=true",
                        feeItemInfo.getFeeItemName(), examItem.getExamItemName());
            }
        }
        if (!changed) {
            log.info("OCR结果合并小结同步检查项无新增，feeItemName={}，targetCount={}，reason=ALREADY_COVERED",
                    feeItemInfo.getFeeItemName(), targets.size());
        }
        return changed;
    }

    private List<ExamItemInfoRequest> resolveSummaryTargetExamItems(FeeItemInfoRequest feeItemInfo, OcrModelResult result) {
        List<ExamItemInfoRequest> examItems = feeItemInfo.getExamItemInfos();
        List<ExamItemInfoRequest> targets = new ArrayList<>();
        if (examItems == null || examItems.isEmpty()) {
            return targets;
        }

        // 1) 优先：模型返回检查项对应的 BO 检查项（含单检查项兜底匹配）
        if (result != null && result.getExamItems() != null) {
            for (OcrExamItemResult ocrItem : result.getExamItems()) {
                ExamItemInfoRequest matched = findExamItem(examItems, ocrItem);
                if (matched != null && !targets.contains(matched)) {
                    targets.add(matched);
                }
            }
        }

        // 2) 其次：matchedRules 目标名
        if (targets.isEmpty() && result != null && result.getMatchedRules() != null) {
            for (OcrExtractionRule rule : result.getMatchedRules()) {
                if (rule == null || isBlank(rule.getExamItemName())) {
                    continue;
                }
                OcrExamItemResult probe = new OcrExamItemResult();
                probe.setExamItemName(rule.getExamItemName());
                ExamItemInfoRequest matched = findExamItem(examItems, probe);
                if (matched != null && !targets.contains(matched)) {
                    targets.add(matched);
                }
            }
        }

        // 3) 兜底：收费项下仅 1 个检查项时直接写该检查项（血液动力学场景）
        if (targets.isEmpty() && examItems.size() == 1) {
            targets.add(examItems.get(0));
        }
        return targets;
    }

    /**
     * 无痛胃肠镜专用：将胃窦/胃体/胃角病理检查结果置于收费项小结最前。
     */
    private boolean prependPainlessGastroscopyPathologyResults(FeeItemInfoRequest feeItemInfo) {
        if (!isPainlessGastroscopyFeeItem(feeItemInfo) || feeItemInfo.getExamItemInfos() == null
                || feeItemInfo.getExamItemInfos().isEmpty()) {
            return false;
        }

        List<String> pathologyResults = new ArrayList<>();
        for (String label : GI_PATHOLOGY_LABELS) {
            String result = findPathologyResultByLabel(feeItemInfo.getExamItemInfos(), label);
            if (!isBlank(result) && pathologyResults.stream().noneMatch(existing -> sameText(existing, result))) {
                pathologyResults.add(result);
            }
        }
        if (pathologyResults.isEmpty()) {
            return false;
        }

        String prefix = String.join(SEPARATOR, pathologyResults);
        String currentSummary = feeItemInfo.getSummary();
        if (startsWithSameText(currentSummary, prefix)) {
            return false;
        }

        String remainingSummary = removeCoveredPrefix(currentSummary, prefix);
        String rebuilt = SummarySanitizer.sanitize(append(prefix, remainingSummary));
        if (isBlank(rebuilt) || sameText(currentSummary, rebuilt)) {
            return false;
        }
        feeItemInfo.setSummary(rebuilt);
        log.info("OCR结果合并无痛胃肠镜病理检查结果前置，feeItemName={}，pathologyResultCount={}",
                feeItemInfo.getFeeItemName(), pathologyResults.size());
        return true;
    }

    private String findPathologyResultByLabel(List<ExamItemInfoRequest> examItems, String label) {
        for (ExamItemInfoRequest examItem : examItems) {
            if (examItem == null || isBlank(examItem.getExamItemValue())) {
                continue;
            }
            String value = examItem.getExamItemValue();
            String extracted = extractLabeledPathologyResult(value, label);
            if (!isBlank(extracted)) {
                return extracted;
            }
            if (matchesName(examItem.getExamItemName(), label)) {
                return label + "：" + value.trim();
            }
        }
        return null;
    }

    private String extractLabeledPathologyResult(String source, String label) {
        if (isBlank(source) || isBlank(label)) {
            return null;
        }
        int start = indexOfLabel(source, label, 0);
        if (start < 0) {
            return null;
        }
        int end = source.length();
        for (String boundaryLabel : GI_PREFIX_BOUNDARY_LABELS) {
            int boundary = indexOfLabel(source, boundaryLabel, start + label.length() + 1);
            if (boundary >= 0 && boundary < end) {
                end = boundary;
            }
        }
        String extracted = source.substring(start, end).trim();
        return trimSeparators(extracted);
    }

    private int indexOfLabel(String source, String label, int fromIndex) {
        int chineseColonIndex = source.indexOf(label + "：", fromIndex);
        int asciiColonIndex = source.indexOf(label + ":", fromIndex);
        if (chineseColonIndex < 0) {
            return asciiColonIndex;
        }
        if (asciiColonIndex < 0) {
            return chineseColonIndex;
        }
        return Math.min(chineseColonIndex, asciiColonIndex);
    }

    private boolean startsWithSameText(String text, String prefix) {
        if (isBlank(text) || isBlank(prefix)) {
            return false;
        }
        return normalize(text).startsWith(normalize(prefix));
    }

    private String removeCoveredPrefix(String currentSummary, String prefix) {
        if (isBlank(currentSummary)) {
            return null;
        }
        String trimmed = trimSeparators(currentSummary);
        if (isBlank(prefix)) {
            return trimmed;
        }
        if (startsWithSameText(trimmed, prefix)) {
            return trimSeparators(trimmed.substring(Math.min(prefix.length(), trimmed.length())));
        }
        int exactIndex = trimmed.indexOf(prefix);
        if (exactIndex >= 0) {
            String before = trimmed.substring(0, exactIndex);
            String after = trimmed.substring(exactIndex + prefix.length());
            return trimSeparators(before + SEPARATOR + after);
        }
        return trimmed;
    }

    private String trimSeparators(String text) {
        if (text == null) {
            return null;
        }
        return text.trim().replaceAll("^[；;\\s]+", "").replaceAll("[；;\\s]+$", "");
    }

    /**
     * 科室小结由同科室收费项小结覆盖式重算：跳过空值，去重后用中文分号拼接。
     */
    boolean rebuildDeptSummaryFromFeeItems(DeptInfoRequest deptInfo) {
        if (deptInfo == null || deptInfo.getFeeItemInfos() == null || deptInfo.getFeeItemInfos().isEmpty()) {
            return false;
        }
        List<String> parts = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (FeeItemInfoRequest feeItemInfo : deptInfo.getFeeItemInfos()) {
            if (feeItemInfo == null || isBlank(feeItemInfo.getSummary())) {
                continue;
            }
            String summary = feeItemInfo.getSummary().trim();
            String normalized = normalize(summary);
            if (normalized.isEmpty() || seen.contains(normalized)) {
                continue;
            }
            seen.add(normalized);
            parts.add(summary);
        }
        String rebuiltSummary = String.join(SEPARATOR, parts);
        if (sameText(deptInfo.getSummary(), rebuiltSummary)) {
            return false;
        }
        deptInfo.setSummary(rebuiltSummary);
        log.info("OCR结果合并科室小结汇总完成，deptName={}，feeItemCount={}，summaryPartCount={}",
                deptInfo.getDeptName(), deptInfo.getFeeItemInfos().size(), parts.size());
        return true;
    }

    private boolean fillIfBlank(String currentValue, String extractedValue, ValueSetter setter) {
        if (!isBlank(currentValue) || isBlank(extractedValue)) {
            return false;
        }
        setter.set(extractedValue);
        return true;
    }

    private String append(String currentValue, String extractedText) {
        if (isBlank(currentValue)) {
            return extractedText;
        }
        return currentValue + SEPARATOR + extractedText;
    }

    private boolean covers(String currentValue, String extractedText) {
        String current = normalize(currentValue);
        String extracted = normalize(extractedText);
        return !current.isEmpty() && !extracted.isEmpty() && current.contains(extracted);
    }

    private boolean sameText(String left, String right) {
        return normalize(left).equals(normalize(right));
    }

    private String normalize(String text) {
        if (text == null) {
            return "";
        }
        return text.replaceAll("[\\s，,。.;；：:、（）()【】\\[\\]{}<>《》\"“”'‘’!！?？]+", "").trim();
    }

    private boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }

    private interface ValueSetter {
        void set(String value);
    }
}
