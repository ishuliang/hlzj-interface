package com.hjk.init.hems.hemsinterface.service.common.ocr;

import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrExtractionRule;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrExtractionRuleMatchItem;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class OcrExtractionRuleServiceTest {

    private final OcrExtractionRuleService service = new OcrExtractionRuleService();

    @Test
    public void testFindCandidates() {
        List<OcrExtractionRule> candidates = service.findCandidates("健康管理中心", "Fibroscan(新)", "Fibroscan(新)", "http://example.com/fibroscan.jpg", "renji-20260603");
        assertEquals(2, candidates.size());
    }

    @Test
    public void shouldFindFibroscanCandidatesByFibroscanDetectionExamItem() {
        List<OcrExtractionRule> candidates = service.findCandidates(
                "健康管理中心",
                "Fibroscan(新)",
                "Fibroscan检测",
                "http://example.com/fibroscan.jpg",
                "renji-20260603");

        assertEquals(2, candidates.size());
        assertTrue(candidates.stream().anyMatch(rule -> "CAP值".equals(rule.getExamItemName())));
        assertTrue(candidates.stream().anyMatch(rule -> "E值".equals(rule.getExamItemName())));
    }

    @Test
    public void shouldFindFibroscanCandidatesWhenFeeAndExamBothNamedDetection() {
        // output.xlsx 中 Fibroscan检测 行：feeItemName=Fibroscan检测, examItemName=Fibroscan检测
        List<OcrExtractionRule> candidates = service.findCandidates(
                "健康管理中心",
                "Fibroscan检测",
                "Fibroscan检测",
                "http://example.com/fibroscan.jpg",
                "renji-20260603");

        assertEquals(2, candidates.size());
        assertTrue(candidates.stream().anyMatch(rule -> "CAP值".equals(rule.getExamItemName())));
        assertTrue(candidates.stream().anyMatch(rule -> "E值".equals(rule.getExamItemName())));
    }

    @Test
    public void shouldLoadRulesByVersion() {
        List<OcrExtractionRule> rules = service.loadRules("renji-20260603");
        assertEquals(37, rules.size());
        assertTrue(rules.stream().anyMatch(rule -> "T值".equals(rule.getExamItemName())));
    }

    @Test
    public void shouldLoadSpecAlignedRuleContent() {
        List<OcrExtractionRule> rules = service.loadRules("renji-20260603");

        OcrExtractionRule capRule = findRule(rules, "CAP值");
        assertEquals("肝脏瞬时弹性硬度值及脂肪变检测", capRule.getImageName());
        assertEquals("检查结果", capRule.getCategory());
        assertEquals("247", capRule.getExpectedResult());
        assertEquals("dB/m", capRule.getUnit());

        OcrExtractionRule rightBapwvRule = findRule(rules, "右侧baPWV");
        assertEquals("动脉血管健康状况评估", rightBapwvRule.getImageName());
        assertEquals("检查结果", rightBapwvRule.getCategory());
        assertEquals("1216", rightBapwvRule.getExpectedResult());
        assertEquals("与健康的47岁男性相比标准范围内；本次检查结果在正常范围内", rightBapwvRule.getSummaryText());

        OcrExtractionRule brcaOtherGenesRule = findRule(rules, "其他基因可报告意义不明确变异列表");
        assertEquals("其他基因检测结果", brcaOtherGenesRule.getImageName());
        assertEquals("检查结果", brcaOtherGenesRule.getCategory());
        assertEquals("病理科", brcaOtherGenesRule.getMatchItems().get(0).getDeptName());

        OcrExtractionRule tRule = findRule(rules, "T值");
        assertEquals("骨密度检测", tRule.getImageName());
        assertFalse(tRule.getMatchItems().isEmpty());
        assertEquals("健康管理中心", tRule.getMatchItems().get(0).getDeptName());
        assertEquals("骨密度（新）", tRule.getMatchItems().get(0).getFeeItemName());
        assertEquals("骨密度（新）", tRule.getMatchItems().get(0).getExamItemName());
        assertEquals("检查结论/检查结果/备注", tRule.getCategory());
        assertEquals("-1.0 > T-score > -2.5 骨量减少，请注意预防。", tRule.getSummaryText());
        assertEquals("-1.7", tRule.getResultText());
        assertEquals("-1.7", tRule.getExpectedResult());

        OcrExtractionRule giDiagnosisRule = findRule(rules, "无痛胃肠镜诊断");
        assertEquals("电子内镜检查报告单", giDiagnosisRule.getImageName());
        assertEquals("诊断/检查结果", giDiagnosisRule.getCategory());
        assertEquals("非活动性胃炎", giDiagnosisRule.getExpectedResult());
        assertTrue(giDiagnosisRule.getSummaryText().contains("电子胃十二指肠镜检查"));
        assertTrue(giDiagnosisRule.getSummaryText().contains("电子结肠镜检查"));

        OcrExtractionRule epithelialRule = findRule(rules, "上皮细胞");
        assertEquals("免疫荧光染色诊断", epithelialRule.getImageName());
        assertEquals("检查结果", epithelialRule.getCategory());
        assertEquals("+", epithelialRule.getExpectedResult());
        assertEquals("++一++++", epithelialRule.getReferenceRange());

        OcrExtractionRule petMrRule = findRule(rules, "核医学科PET-MR");
        assertEquals("核医学科PET-MR", petMrRule.getImageName());
        assertEquals("检查结论", petMrRule.getCategory());

        OcrExtractionRule hybridizationRule = findRule(rules, "原位杂交");
        assertEquals("原位杂交诊断", hybridizationRule.getImageName());
        assertEquals("检查结论", hybridizationRule.getCategory());

        OcrExtractionRule gastricAntrumRule = findRule(rules, "胃窦");
        assertEquals("消化疾病研究所病理", gastricAntrumRule.getImageName());
        assertEquals("诊断/检查结果", gastricAntrumRule.getCategory());
        assertEquals("慢性炎症±；萎缩+；小凹上皮增生", gastricAntrumRule.getExpectedResult());
        assertEquals("慢性炎症±；萎缩+；小凹上皮增生", gastricAntrumRule.getResultText());
        assertTrue(gastricAntrumRule.getSummaryText().contains("胃窦2块"));
        assertTrue(gastricAntrumRule.getSummaryText().contains("病理诊断：慢性萎缩性胃窦炎"));
        assertEquals("内窥镜室", gastricAntrumRule.getMatchItems().get(0).getDeptName());
        assertEquals("无痛胃肠镜", gastricAntrumRule.getMatchItems().get(0).getFeeItemName());
        assertEquals("无痛胃肠镜", gastricAntrumRule.getMatchItems().get(0).getExamItemName());

        OcrExtractionRule gastricBodyRule = findRule(rules, "胃体");
        assertEquals("消化疾病研究所病理", gastricBodyRule.getImageName());
        assertEquals("", gastricBodyRule.getExpectedResult());

        OcrExtractionRule gastricAngleRule = findRule(rules, "胃角");
        assertEquals("消化疾病研究所病理", gastricAngleRule.getImageName());
        assertEquals("", gastricAngleRule.getExpectedResult());

        OcrExtractionRule avScoreRule = findRule(rules, "AV评分");
        assertEquals("免疫荧光染色诊断", avScoreRule.getImageName());
        assertEquals("3", avScoreRule.getExpectedResult());
        assertEquals("0-3", avScoreRule.getReferenceRange());
    }

    @Test
    public void shouldFindCandidatesWithConfiguredMatchItem() {
        List<OcrExtractionRule> candidates = service.findCandidates(
                "健康管理中心",
                "骨密度（新）",
                "骨密度（新）",
                "http://example.com/bone-density.jpg",
                "renji-20260603");

        assertEquals(1, candidates.size());
        assertEquals("T值", candidates.get(0).getExamItemName());
    }

    @Test
    public void shouldNotUseImageOrPartialNameAsFallbackWhenContextDoesNotMatchRule() {
        List<OcrExtractionRule> candidates = service.findCandidates(
                "内科",
                "内科检查",
                "T值",
                "http://example.com/骨密度检测/bone-density.jpg",
                "renji-20260603");

        assertTrue(candidates.isEmpty());
    }

    @Test
    public void shouldFindTargetsByActualDeptFeeAndExamItemFromNewExcel() {
        List<OcrExtractionRule> candidates = service.findCandidates(
                "病理科",
                "生殖道分泌物免疫荧光染色诊断",
                "生殖道分泌物免疫荧光染色诊断",
                "http://example.com/immunofluorescence.jpg",
                "renji-20260603");

        assertEquals(15, candidates.size());
        assertTrue(candidates.stream().anyMatch(rule -> "白细胞".equals(rule.getExamItemName())));
        assertTrue(candidates.stream().anyMatch(rule -> "AV评分".equals(rule.getExamItemName())));
        assertTrue(candidates.stream().allMatch(rule -> "免疫荧光染色诊断".equals(rule.getImageName())));
    }

    @Test
    public void shouldNotMatchWhenActualBusinessTripleIsDifferentFromNewExcel() {
        List<OcrExtractionRule> candidates = service.findCandidates(
                "检验科",
                "免疫荧光染色诊断",
                "白细胞",
                "http://example.com/immunofluorescence.jpg",
                "renji-20260603");

        assertTrue(candidates.isEmpty());
    }

    @Test
    public void shouldFindGiPathologyCandidatesByLocationFields() {
        List<OcrExtractionRule> candidates = service.findCandidates(
                "内窥镜室",
                "无痛胃肠镜",
                "无痛胃肠镜",
                "http://example.com/gi-pathology.jpg",
                "renji-20260603");

        assertTrue(candidates.stream().anyMatch(rule -> "无痛胃肠镜诊断".equals(rule.getExamItemName())));
        assertTrue(candidates.stream().anyMatch(rule -> "胃窦".equals(rule.getExamItemName())));
        assertTrue(candidates.stream().anyMatch(rule -> "胃体".equals(rule.getExamItemName())));
        assertTrue(candidates.stream().anyMatch(rule -> "胃角".equals(rule.getExamItemName())));
        assertTrue(candidates.stream().filter(rule -> "消化疾病研究所病理".equals(rule.getImageName())).count() >= 3);
    }

    @Test
    public void shouldMatchAnyConfiguredContextItemExactly() throws Exception {
        OcrExtractionRuleService localService = new OcrExtractionRuleService();
        OcrExtractionRule rule = new OcrExtractionRule();
        rule.setImageName("图片A");
        rule.setExamItemName("检查项A");
        rule.setCategory("检查结果");
        rule.setMatchItems(Arrays.asList(
                buildMatchItem("科室A", "收费项A", "检查项A"),
                buildMatchItem("科室B", "收费项B", "检查项A")));
        readRuleCache(localService).put("renji-20260603", Collections.singletonList(rule));

        List<OcrExtractionRule> matchedCandidates = localService.findCandidates(
                "科室B",
                "收费项B",
                "检查项A",
                "http://example.com/image-a.jpg",
                "renji-20260603");
        List<OcrExtractionRule> mismatchedCandidates = localService.findCandidates(
                "科室B",
                "收费项A",
                "检查项A",
                "http://example.com/image-a.jpg",
                "renji-20260603");

        assertEquals(1, matchedCandidates.size());
        assertEquals("检查项A", matchedCandidates.get(0).getExamItemName());
        assertTrue(mismatchedCandidates.isEmpty());
    }

    @Test
    public void shouldFindLiverElasticityCandidates() {
        // 现行仁济规则以健康管理中心/Fibroscan(新) 为准（历史 B超/超声弹性成像 已迁出主规则）。
        List<OcrExtractionRule> candidates = service.findCandidates(
                "健康管理中心",
                "Fibroscan(新)",
                "fibroscan新",
                "http://example.com/liver.jpg",
                "renji-20260603");

        assertEquals(2, candidates.size());
        assertTrue(candidates.stream().anyMatch(rule -> "CAP值".equals(rule.getExamItemName())));
        assertTrue(candidates.stream().anyMatch(rule -> "E值".equals(rule.getExamItemName())));
    }

    @Test
    public void shouldMatchBrcaRulesByDeptAndFeeItemWhenExamItemNameHasUpstreamTypo() {
        List<OcrExtractionRule> candidates = service.findCandidates(
                "病理科",
                "BRCA1和BRCA2基因检测（拓展）",
                "RCA1和BRCA2基因检测（拓展）",
                "http://example.com/brca.jpg",
                "renji-20260603");

        assertFalse(candidates.isEmpty());
        assertTrue(candidates.stream().anyMatch(rule -> "BRCA1致病性/疑似致病性胚系变异".equals(rule.getExamItemName())));
        assertTrue(candidates.stream().allMatch(rule ->
                rule.getMatchItems().stream().allMatch(matchItem ->
                        "BRCA1和BRCA2基因检测（拓展）".equals(matchItem.getExamItemName()))));
    }

    @Test
    public void shouldFindImmunofluorescenceCandidates() {
        List<OcrExtractionRule> candidates = service.findCandidates(
                "病理科",
                "生殖道分泌物免疫荧光染色诊断",
                "生殖道分泌物免疫荧光染色诊断",
                "http://example.com/immunofluorescence.jpg",
                "renji-20260603");

        assertEquals(15, candidates.size());
        assertTrue(candidates.stream().anyMatch(rule -> "白细胞".equals(rule.getExamItemName())));
        assertTrue(candidates.stream().anyMatch(rule -> "上皮细胞".equals(rule.getExamItemName())));
    }

    @Test
    public void shouldFindLaterImmunofluorescenceCandidates() {
        List<OcrExtractionRule> avCandidates = service.findCandidates(
                "检验科",
                "免疫荧光染色诊断",
                "AV评分",
                "http://example.com/immunofluorescence.jpg",
                "renji-20260603");
        List<OcrExtractionRule> streptococcusCandidates = service.findCandidates(
                "检验科",
                "免疫荧光染色诊断",
                "链球菌",
                "http://example.com/immunofluorescence.jpg",
                "renji-20260603");

        assertTrue(avCandidates.isEmpty());
        assertTrue(streptococcusCandidates.isEmpty());
    }

    @Test
    public void shouldNormalizeCommonSymbolVariants() {
        List<String> examItemNames = Arrays.asList("骨密度（新）", "骨密度(新)", "【骨密度（新）】", "骨密度 （新）");
        for (String examItemName : examItemNames) {
            List<OcrExtractionRule> candidates = service.findCandidates(
                    "健康管理中心",
                    "骨密度（新）",
                    examItemName,
                    "http://example.com/bone-density.jpg",
                    "renji-20260603");

            assertFalse(candidates.isEmpty());
            assertEquals("T值", candidates.get(0).getExamItemName());
        }
    }

    @Test
    public void shouldUseCachedRulesAcrossRepeatedCalls() {
        assertFalse(service.loadRules("renji-20260603").isEmpty());
        assertFalse(service.loadRules("renji-20260603").isEmpty());
        assertFalse(service.findCandidates(
                "健康管理中心",
                "骨密度（新）",
                "骨密度（新）",
                "http://example.com/bone-density.jpg",
                "renji-20260603").isEmpty());
    }

    @Test
    public void shouldProtectCachedRulesWhenLoadedRuleIsMutated() {
        OcrExtractionRuleService localService = new OcrExtractionRuleService();
        List<OcrExtractionRule> rules = localService.loadRules("renji-20260603");
        findRule(rules, "T值").setExamItemName("污染项");

        List<OcrExtractionRule> nextRules = localService.loadRules("renji-20260603");

        assertTrue(nextRules.stream().anyMatch(rule -> "T值".equals(rule.getExamItemName())));
        assertFalse(nextRules.stream().anyMatch(rule -> "污染项".equals(rule.getExamItemName())));
    }

    @Test
    public void shouldProtectCachedRulesWhenCandidateIsMutated() {
        OcrExtractionRuleService localService = new OcrExtractionRuleService();
        List<OcrExtractionRule> candidates = localService.findCandidates(
                "健康管理中心",
                "骨密度（新）",
                "骨密度（新）",
                "http://example.com/bone-density.jpg",
                "renji-20260603");
        assertFalse(candidates.isEmpty());
        candidates.get(0).setExamItemName("污染项");
        candidates.get(0).getMatchItems().get(0).setExamItemName("污染项");

        List<OcrExtractionRule> nextCandidates = localService.findCandidates(
                "健康管理中心",
                "骨密度（新）",
                "骨密度（新）",
                "http://example.com/bone-density.jpg",
                "renji-20260603");

        assertFalse(nextCandidates.isEmpty());
        assertEquals("T值", nextCandidates.get(0).getExamItemName());
    }

    @Test
    public void shouldCacheRulesByRuleVersion() throws Exception {
        assertFalse(service.loadRules("renji-20260603").isEmpty());
        assertFalse(service.loadRules("renji-20261231").isEmpty());

        Map<String, List<OcrExtractionRule>> ruleCache = readRuleCache(service);
        assertTrue(ruleCache.containsKey("renji-20260603"));
        assertTrue(ruleCache.containsKey("renji-20261231"));
        assertEquals(2, ruleCache.size());
    }

    @Test
    public void shouldReturnEmptyRulesForInvalidVersion() {
        assertTrue(service.loadRules("").isEmpty());
        assertTrue(service.loadRules("renji").isEmpty());
        assertTrue(service.loadRules("renji-latest").isEmpty());
    }

    @Test
    public void shouldReturnEmptyCandidatesForUnrelatedContext() {
        List<OcrExtractionRule> candidates = service.findCandidates(
                "内科",
                "内科检查",
                "心率",
                "http://example.com/heart.jpg",
                "renji-20260603");

        assertTrue(candidates.isEmpty());
    }

    private OcrExtractionRule findRule(List<OcrExtractionRule> rules, String examItemName) {
        return rules.stream()
                .filter(rule -> examItemName.equals(rule.getExamItemName()))
                .findFirst()
                .orElseThrow(AssertionError::new);
    }

    @SuppressWarnings("unchecked")
    private Map<String, List<OcrExtractionRule>> readRuleCache(OcrExtractionRuleService service) throws Exception {
        Field ruleCacheField = OcrExtractionRuleService.class.getDeclaredField("ruleCache");
        ruleCacheField.setAccessible(true);
        return (Map<String, List<OcrExtractionRule>>) ruleCacheField.get(service);
    }

    private OcrExtractionRuleMatchItem buildMatchItem(String deptName, String feeItemName, String examItemName) {
        OcrExtractionRuleMatchItem matchItem = new OcrExtractionRuleMatchItem();
        matchItem.setDeptName(deptName);
        matchItem.setFeeItemName(feeItemName);
        matchItem.setExamItemName(examItemName);
        return matchItem;
    }
}
