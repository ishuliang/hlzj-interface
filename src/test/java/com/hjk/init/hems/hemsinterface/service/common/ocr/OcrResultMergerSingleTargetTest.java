package com.hjk.init.hems.hemsinterface.service.common.ocr;

import com.hjk.init.hems.hemsinterface.domain.bo.DeptInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ExamItemInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.FeeItemInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrExamItemResult;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrExtractionRule;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrModelResult;
import org.junit.Test;

import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class OcrResultMergerSingleTargetTest {

    @Test
    public void mergeShouldWriteExtractedTargetToSingleCurrentExamItemWhenNamesDiffer() {
        FeeItemInfoRequest feeItemInfo = new FeeItemInfoRequest();
        ExamItemInfoRequest currentExamItem = new ExamItemInfoRequest();
        currentExamItem.setExamItemName("骨密度(新)");
        feeItemInfo.setExamItemInfos(Collections.singletonList(currentExamItem));

        OcrExamItemResult extracted = new OcrExamItemResult();
        extracted.setExamItemName("T值");
        extracted.setResultValue("1.4");

        OcrExtractionRule matchedRule = new OcrExtractionRule();
        matchedRule.setExamItemName("T值");

        OcrModelResult result = new OcrModelResult();
        result.setMatched(true);
        result.setConfidence(0.95);
        result.setExamItems(Collections.singletonList(extracted));
        result.setMatchedRules(Collections.singletonList(matchedRule));

        boolean changed = new OcrResultMerger().merge(new DeptInfoRequest(), feeItemInfo, result);

        assertTrue(changed);
        assertEquals("T值：1.4", currentExamItem.getExamItemValue());
    }
}
