package com.hjk.init.hems.hemsinterface.domain.bo.ocr;

import lombok.Data;

import java.util.List;

@Data
public class OcrDerivedExamItemRule {
    private String feeItem;
    private List<OcrDerivedExamItemRuleItem> items;
}
