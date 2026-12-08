package com.hjk.init.hems.hemsinterface.util;

import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientFeeItem;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;

public class SummaryReviewUtilTest {

    @Test
    public void shouldBuildFromFeeItemSummariesWithFeeItemNamePrefix() {
        VocaPatientFeeItem fee1 = fee("肝功能", "ALT升高");
        VocaPatientFeeItem fee2 = fee("血常规", "白细胞偏高");

        String result = SummaryReviewUtil.buildFromFeeItemSummaries(Arrays.asList(fee1, fee2));

        assertEquals("肝功能：ALT升高\n\n血常规：白细胞偏高", result);
    }

    @Test
    public void shouldFilterNormalLinesPerFeeItemAndKeepAbnormal() {
        VocaPatientFeeItem fee = fee("腹部B超", "脂肪肝\n未见明显异常\n胆囊壁毛糙");

        String result = SummaryReviewUtil.buildFromFeeItemSummaries(Collections.singletonList(fee));

        assertEquals("腹部B超：脂肪肝\n胆囊壁毛糙", result);
    }

    @Test
    public void shouldDeduplicateRepeatedLinesAcrossFeeItems() {
        VocaPatientFeeItem fee1 = fee("既往史", "既往史：腹股沟手术；乳腺手术");
        VocaPatientFeeItem fee2 = fee("既往史", "既往史：腹股沟手术；乳腺手术");
        VocaPatientFeeItem fee3 = fee("骨密度（新）", "骨密度（新）：-1.0 > T-score > -2.5 骨量减少，请注意预防。");
        VocaPatientFeeItem fee4 = fee("骨密度（新）", "骨密度（新）：-1.0 > T-score > -2.5 骨量减少，请注意预防。");

        String result = SummaryReviewUtil.buildFromFeeItemSummaries(Arrays.asList(fee1, fee2, fee3, fee4));

        assertEquals("既往史：既往史：腹股沟手术；乳腺手术\n\n骨密度（新）：骨密度（新）：-1.0 > T-score > -2.5 骨量减少，请注意预防。", result);
    }

    @Test
    public void shouldSkipBlankNameOrEmptyAfterFilter() {
        VocaPatientFeeItem blankName = fee("  ", "ALT升高");
        VocaPatientFeeItem allNormal = fee("心电图", "正常心电图");
        VocaPatientFeeItem keep = fee("血常规", "血红蛋白偏低");

        String result = SummaryReviewUtil.buildFromFeeItemSummaries(Arrays.asList(blankName, allNormal, keep));

        assertEquals("血常规：血红蛋白偏低", result);
    }

    @Test
    public void shouldKeepAbnormalGiSummaryWhenSameLineContainsNormalColonoscopyConclusion() {
        VocaPatientFeeItem fee = fee("无痛胃肠镜",
                "胃窦：慢性炎症±；+；电子胃十二指肠镜检查：非活动性胃炎；电子结肠镜检查：结肠、直肠未见异常；病理诊断：慢性非萎缩性胃窦炎");

        String result = SummaryReviewUtil.buildFromFeeItemSummaries(Collections.singletonList(fee));

        assertEquals("无痛胃肠镜：胃窦：慢性炎症±；+；电子胃十二指肠镜检查：非活动性胃炎；病理诊断：慢性非萎缩性胃窦炎", result);
    }

    @Test
    public void shouldReturnEmptyWhenNoFeeItems() {
        assertEquals("", SummaryReviewUtil.buildFromFeeItemSummaries(null));
        assertEquals("", SummaryReviewUtil.buildFromFeeItemSummaries(Collections.emptyList()));
    }

    private static VocaPatientFeeItem fee(String name, String summary) {
        VocaPatientFeeItem item = new VocaPatientFeeItem();
        item.setFeeItemName(name);
        item.setSummary(summary);
        return item;
    }
}
