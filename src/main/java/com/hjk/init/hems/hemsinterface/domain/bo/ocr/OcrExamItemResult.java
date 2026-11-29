package com.hjk.init.hems.hemsinterface.domain.bo.ocr;

import lombok.Data;

@Data
public class OcrExamItemResult {
    private String examItemName;
    private String resultValue;
    private String unit;
    private String referenceRange;
    private String diagnosisText;
    private Double confidence;
}
