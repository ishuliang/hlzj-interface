package com.hjk.init.hems.hemsinterface.domain.bo.ocr;

import lombok.Data;

import java.util.List;

@Data
public class OcrModelResult {
    private Boolean matched;
    private Double confidence;
    private List<OcrExtractionRule> matchedRules;
    private List<OcrExamItemResult> examItems;
    private OcrSummaryMerge summaryMerge;
    private List<String> warnings;
}
