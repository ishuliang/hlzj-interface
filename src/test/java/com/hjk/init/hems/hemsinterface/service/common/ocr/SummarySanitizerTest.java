package com.hjk.init.hems.hemsinterface.service.common.ocr;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SummarySanitizerTest {

    @Test
    void shouldRemoveLeadingPunctuation() {
        assertEquals("(1)血压升高", SummarySanitizer.sanitize("。(1)血压升高"));
    }

    @Test
    void shouldNormalizeRepeatedPunctuation() {
        assertEquals("眼底未见明显异常。与健康的49岁男性相比标准范围内",
                SummarySanitizer.sanitize("眼底未见明显异常。。与健康的49岁男性相比标准范围内"));
    }

    @Test
    void shouldNormalizeMixedPunctuation() {
        assertEquals("眼底未见明显异常。与健康的49岁男性相比标准范围内",
                SummarySanitizer.sanitize("眼底未见明显异常；。与健康的49岁男性相比标准范围内"));
    }

    @Test
    void shouldDeduplicateAbandonSentence() {
        assertEquals("体检者放弃此项目检查。",
                SummarySanitizer.sanitize("体检者放弃此项目检查。体检者放弃此项目检查。"));
    }

    @Test
    void shouldDeduplicateMultipleAbandonSentence() {
        assertEquals("体检者放弃此项目检查。",
                SummarySanitizer.sanitize("。体检者放弃此项目检查。体检者放弃此项目检查。体检者放弃此项目检查。"));
    }

    @Test
    void shouldDeduplicateSameSentence() {
        assertEquals("甘油三酯升高 1.75 mmol/L。",
                SummarySanitizer.sanitize("甘油三酯升高 1.75 mmol/L。甘油三酯升高 1.75 mmol/L。"));
    }

    @Test
    void shouldDeduplicateSameSentenceAcrossLineBreaks() {
        assertEquals("甘油三酯升高 1.75 mmol/L\n尿酸升高 527 μmol/L。",
                SummarySanitizer.sanitize("甘油三酯升高 1.75 mmol/L。\n甘油三酯升高 1.75 mmol/L。\n尿酸升高 527 μmol/L。"));
    }

    @Test
    void shouldRemoveGenericNormalPrefixWhenSpecificConclusionFollows() {
        assertEquals("眼底未见明显异常",
                SummarySanitizer.sanitize("无。无。眼底未见明显异常"));
    }

    @Test
    void shouldRemoveMixedGenericNormalPrefixWhenSpecificConclusionFollows() {
        assertEquals("眼底未见明显异常",
                SummarySanitizer.sanitize("未见明显异常。无。眼底未见明显异常"));
    }

    @Test
    void shouldKeepGenericNormalSentenceWhenNoSpecificConclusionFollows() {
        assertEquals("血压升高",
                SummarySanitizer.sanitize("无。无。血压升高"));
    }

    @Test
    void shouldKeepSingleGenericNormalSentence() {
        assertEquals("未见明显异常",
                SummarySanitizer.sanitize("未见明显异常"));
    }

    @Test
    void shouldKeepMultilineSummary() {
        assertEquals("头颅MR平扫颅内未见明显异常\n双侧大脑后动脉粗细不均",
                SummarySanitizer.sanitize("头颅MR平扫颅内未见明显异常。\n双侧大脑后动脉粗细不均"));
    }

    @Test
    void shouldCollapseExtraBlankLines() {
        assertEquals("头颅MR平扫颅内未见明显异常\n双侧大脑后动脉粗细不均",
                SummarySanitizer.sanitize("头颅MR平扫颅内未见明显异常。\n\n\n双侧大脑后动脉粗细不均"));
    }

    @Test
    void shouldTrimLeadingBlankAndPunctuationTogether() {
        assertEquals("尿糖(GLU)升高 4+",
                SummarySanitizer.sanitize("  。；，、尿糖(GLU)升高 4+"));
    }

    @Test
    void shouldKeepSentenceOrderWhenDeduplicating() {
        assertEquals("甘油三酯升高 1.75 mmol/L。尿酸升高 527 μmol/L。",
                SummarySanitizer.sanitize("甘油三酯升高 1.75 mmol/L。尿酸升高 527 μmol/L。甘油三酯升高 1.75 mmol/L。"));
    }

    @Test
    void shouldHandleRenjiLikeCombinedSample() {
        assertEquals("(1)PLT体积分布宽度%偏低 9.7 fl(2)大血小板比率偏低 18.0 %。体检者放弃此项目检查。同型半胱氨酸升高 30.4 umol/L。",
                SummarySanitizer.sanitize("。(1)PLT体积分布宽度%偏低 9.7 fl(2)大血小板比率偏低 18.0 %。体检者放弃此项目检查。体检者放弃此项目检查。同型半胱氨酸升高 30.4 umol/L。"));
    }
}
