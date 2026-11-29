package com.hjk.init.hems.hemsinterface.service.common.ocr;

import com.hjk.init.hems.hemsinterface.domain.bo.ocr.*;
import org.junit.Test;

import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class OcrBoCompileTest {

    @Test
    public void ocrBoShouldHoldModelResult() {
        OcrExamItemResult item = new OcrExamItemResult();
        item.setExamItemName("T值");
        item.setResultValue("-1.7");
        item.setConfidence(0.9D);

        OcrSummaryMerge summary = new OcrSummaryMerge();
        summary.setAction("REPLACE");
        summary.setMergedSummary("骨量减少，请注意预防。");

        OcrModelResult result = new OcrModelResult();
        result.setMatched(true);
        result.setConfidence(0.92D);
        result.setExamItems(Collections.singletonList(item));
        result.setSummaryMerge(summary);

        assertTrue(result.getMatched());
        assertEquals("T值", result.getExamItems().get(0).getExamItemName());
        assertEquals("REPLACE", result.getSummaryMerge().getAction());
        assertEquals(OcrApplyStatus.APPLIED.name(), "APPLIED");
    }
}
