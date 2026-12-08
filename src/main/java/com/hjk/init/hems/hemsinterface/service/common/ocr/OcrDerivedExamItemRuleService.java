package com.hjk.init.hems.hemsinterface.service.common.ocr;

import com.alibaba.fastjson.JSON;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrDerivedExamItemRule;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrDerivedExamItemRuleItem;
import com.hjk.init.hems.hemsinterface.util.Py;
import lombok.extern.slf4j.Slf4j;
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
import java.util.concurrent.atomic.AtomicReference;

@Slf4j
@Service
public class OcrDerivedExamItemRuleService {

    private static final String RESOURCE_PATH = "ocr/derived-exam-item-rules.json";
    private static final String OMITTED_SYMBOLS_REGEX = "[\\s\\u3000()（）\\[\\]【】《》_\\-－—–]+";

    private final AtomicReference<List<OcrDerivedExamItemRule>> cachedRules = new AtomicReference<>();

    public DerivedExamItem resolve(String feeItemName, String ocrExamItemName) {
        if (isBlank(feeItemName) || isBlank(ocrExamItemName)) {
            return null;
        }
        String normalizedFeeItemName = normalize(feeItemName);
        String normalizedOcrExamItemName = normalize(ocrExamItemName);
        for (OcrDerivedExamItemRule rule : loadRules()) {
            if (rule == null || !normalizedFeeItemName.equals(normalize(rule.getFeeItem()))) {
                continue;
            }
            if (rule.getItems() == null || rule.getItems().isEmpty()) {
                continue;
            }
            for (OcrDerivedExamItemRuleItem item : rule.getItems()) {
                if (item == null || !normalizedOcrExamItemName.equals(normalize(item.getName()))) {
                    continue;
                }
                return new DerivedExamItem(item.getName(), Py.codeOf(item.getName()), item.getUnit());
            }
        }
        return null;
    }

    private List<OcrDerivedExamItemRule> loadRules() {
        List<OcrDerivedExamItemRule> rules = cachedRules.get();
        if (rules != null) {
            return rules;
        }
        List<OcrDerivedExamItemRule> loadedRules = loadRulesFromResource();
        if (cachedRules.compareAndSet(null, loadedRules)) {
            return loadedRules;
        }
        return cachedRules.get();
    }

    private List<OcrDerivedExamItemRule> loadRulesFromResource() {
        ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
        if (classLoader == null) {
            classLoader = OcrDerivedExamItemRuleService.class.getClassLoader();
        }
        try (InputStream inputStream = classLoader.getResourceAsStream(RESOURCE_PATH)) {
            if (inputStream == null) {
                log.warn("OCR派生检查项规则文件不存在，resource={}", RESOURCE_PATH);
                return Collections.emptyList();
            }
            List<OcrDerivedExamItemRule> rules = JSON.parseArray(readUtf8(inputStream), OcrDerivedExamItemRule.class);
            if (rules == null || rules.isEmpty()) {
                return Collections.emptyList();
            }
            return Collections.unmodifiableList(new ArrayList<>(rules));
        } catch (Exception e) {
            log.warn("OCR派生检查项规则加载失败，resource={}，reason={}", RESOURCE_PATH, e.getClass().getSimpleName());
            return Collections.emptyList();
        }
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

    private String normalize(String value) {
        if (value == null) {
            return "";
        }
        String halfWidthValue = Normalizer.normalize(value, Normalizer.Form.NFKC);
        return halfWidthValue.toLowerCase(Locale.ROOT)
                .replaceAll(OMITTED_SYMBOLS_REGEX, "");
    }

    private boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }

    public static class DerivedExamItem {
        private final String examItemName;
        private final String examItemId;
        private final String unit;

        public DerivedExamItem(String examItemName, String examItemId, String unit) {
            this.examItemName = examItemName;
            this.examItemId = examItemId;
            this.unit = unit;
        }

        public String getExamItemName() {
            return examItemName;
        }

        public String getExamItemId() {
            return examItemId;
        }

        public String getUnit() {
            return unit;
        }
    }
}
