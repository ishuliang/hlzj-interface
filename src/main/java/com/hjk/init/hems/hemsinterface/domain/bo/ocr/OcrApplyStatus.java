package com.hjk.init.hems.hemsinterface.domain.bo.ocr;

public enum OcrApplyStatus {
    SKIPPED_NO_RULE,
    SKIPPED_IMAGE_FAILED,
    SKIPPED_MODEL_FAILED,
    SKIPPED_PARSE_FAILED,
    SKIPPED_LOW_CONFIDENCE,
    NO_CHANGE,
    APPLIED
}
