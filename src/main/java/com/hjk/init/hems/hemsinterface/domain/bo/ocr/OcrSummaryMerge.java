package com.hjk.init.hems.hemsinterface.domain.bo.ocr;

import lombok.Data;

@Data
public class OcrSummaryMerge {
    private String action;
    private String appendText;
    private String mergedSummary;
    private String reason;
}
