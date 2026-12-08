package com.hjk.init.hems.hemsinterface.domain.bo.ocr;

import lombok.Data;

import java.util.List;

@Data
public class OcrExtractionRule {
    private List<OcrExtractionRuleMatchItem> matchItems;
    private String imageName;
    private String examItemName;
    private String category;
    private String summaryText;
    private String resultText;
    private String expectedResult;
    private String unit;
    private String referenceRange;
}
