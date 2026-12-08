package com.hjk.init.hems.hemsinterface.domain.bo.ocr;

import lombok.Data;

@Data
public class OcrModelRequest {
    private String prompt;
    private String imageUrl;
    private String modelName;
    private Integer maxTokens;
}
