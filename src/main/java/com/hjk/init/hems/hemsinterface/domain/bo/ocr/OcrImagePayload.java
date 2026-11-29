package com.hjk.init.hems.hemsinterface.domain.bo.ocr;

import lombok.Data;

@Data
public class OcrImagePayload {
    private String imageUrl;
    private String mimeType;
    private long bytes;
}
