package com.hjk.init.hems.hemsinterface.service.common.ocr;

import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrModelRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrModelResult;

public interface MultimodalModelClient {
    OcrModelResult extract(OcrModelRequest request);
}
