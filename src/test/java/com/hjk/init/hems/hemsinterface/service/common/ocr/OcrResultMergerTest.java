package com.hjk.init.hems.hemsinterface.service.common.ocr;

import com.hjk.init.hems.hemsinterface.domain.bo.DeptInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ExamItemInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.FeeItemInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrExamItemResult;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrExtractionRule;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrModelResult;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrSummaryMerge;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;

public class OcrResultMergerTest {

    private final OcrResultMerger merger = new OcrResultMerger();

    @Test
    public void mergeAppendsMissingOcrContentToEmptyAndExistingExamItemValue() {
        DeptInfoRequest deptInfo = dept();
        FeeItemInfoRequest feeItemInfo = fee(
                examItem("血红蛋白", null),
                examItem("白细胞", "原有结果")
        );
        OcrModelResult result = result(
                item("血红蛋白", "130", null, null, null),
                item("白细胞", "5.2", null, null, "正常")
        );

        boolean changed = merger.merge(deptInfo, feeItemInfo, result);

        assertThat(changed).isTrue();
        assertThat(feeItemInfo.getExamItemInfos().get(0).getExamItemValue()).isEqualTo("血红蛋白：130");
        assertThat(feeItemInfo.getExamItemInfos().get(1).getExamItemValue()).isEqualTo("原有结果；白细胞：5.2；正常");
    }

    @Test
    public void mergeDoesNotAppendAlreadyCoveredContent() {
        FeeItemInfoRequest feeItemInfo = fee(examItem("血红蛋白", "血红蛋白 130g/L；正常"));
        OcrModelResult result = result(item("血红蛋白", "130 g/L", null, null, "正常"));

        boolean changed = merger.merge(dept(), feeItemInfo, result);

        assertThat(changed).isFalse();
        assertThat(feeItemInfo.getExamItemInfos().get(0).getExamItemValue()).isEqualTo("血红蛋白 130g/L；正常");
    }

    @Test
    public void mergeUpdatesMultipleExistingExamItemsFromOneModelResult() {
        FeeItemInfoRequest feeItemInfo = fee(
                examItem("红细胞", null),
                examItem("血小板", null),
                examItem("血红蛋白", null)
        );
        OcrModelResult result = result(
                item("红细胞", "4.3", null, null, null),
                item("血小板", "210", null, null, null)
        );

        boolean changed = merger.merge(dept(), feeItemInfo, result);

        assertThat(changed).isTrue();
        assertThat(feeItemInfo.getExamItemInfos().get(0).getExamItemValue()).isEqualTo("红细胞：4.3");
        assertThat(feeItemInfo.getExamItemInfos().get(1).getExamItemValue()).isEqualTo("血小板：210");
        assertThat(feeItemInfo.getExamItemInfos().get(2).getExamItemValue()).isNull();
    }

    @Test
    public void mergeOnlyWritesExamItemsAllowedByMatchedRules() {
        FeeItemInfoRequest feeItemInfo = fee(
                examItem("TargetA", null),
                examItem("TargetB", null)
        );
        OcrModelResult result = result(
                item("TargetA", "A-value", null, null, null),
                item("TargetB", "B-value", null, null, null)
        );
        result.setMatchedRules(Collections.singletonList(rule("TargetA")));

        boolean changed = merger.merge(dept(), feeItemInfo, result);

        assertThat(changed).isTrue();
        assertThat(feeItemInfo.getExamItemInfos().get(0).getExamItemValue()).isEqualTo("TargetA：A-value");
        assertThat(feeItemInfo.getExamItemInfos().get(1).getExamItemValue()).isNull();
    }

    @Test
    public void mergeDoesNotCreateExamItemWhenModelItemCannotBeMatchedUnderFeeItem() {
        // 多检查项时必须按名称匹配；匹配不到则不新增检查项。
        FeeItemInfoRequest feeItemInfo = fee(
                examItem("血红蛋白", null),
                examItem("白细胞", null)
        );
        OcrModelResult result = result(item("尿蛋白", "阴性", null, null, null));

        boolean changed = merger.merge(dept(), feeItemInfo, result);

        assertThat(changed).isFalse();
        assertThat(feeItemInfo.getExamItemInfos()).hasSize(2);
        assertThat(feeItemInfo.getExamItemInfos().get(0).getExamItemValue()).isNull();
        assertThat(feeItemInfo.getExamItemInfos().get(1).getExamItemValue()).isNull();
    }

    @Test
    public void mergeHandlesSummaryKeepAppendAndReplace() {
        DeptInfoRequest keepDept = dept();
        keepDept.setSummary("科室原小结");
        FeeItemInfoRequest keepFee = fee(examItem("血红蛋白", "130"));
        keepFee.setSummary("原小结");
        keepDept.setFeeItemInfos(Collections.singletonList(keepFee));
        OcrModelResult keepResult = result();
        keepResult.setSummaryMerge(summary("KEEP", "新小结", "替换小结"));

        boolean keepChanged = merger.merge(keepDept, keepFee, keepResult);

        assertThat(keepChanged).isFalse();
        assertThat(keepFee.getSummary()).isEqualTo("原小结");
        assertThat(keepDept.getSummary()).isEqualTo("科室原小结");

        DeptInfoRequest appendDept = dept();
        appendDept.setSummary("科室原小结");
        FeeItemInfoRequest appendFee = fee(examItem("血红蛋白", "130"));
        appendFee.setSummary("原小结");
        appendDept.setFeeItemInfos(Collections.singletonList(appendFee));
        OcrModelResult appendResult = result();
        appendResult.setSummaryMerge(summary("APPEND", "建议复查", null));

        boolean appendChanged = merger.merge(appendDept, appendFee, appendResult);

        assertThat(appendChanged).isTrue();
        assertThat(appendFee.getSummary()).isEqualTo("原小结；建议复查");
        assertThat(appendDept.getSummary()).isEqualTo("原小结；建议复查");

        DeptInfoRequest duplicateAppendDept = dept();
        duplicateAppendDept.setSummary("原小结，建议复查");
        // 收费项小结已覆盖结论，但检查结果尚未写入时，仍应同步结论到检查项。
        FeeItemInfoRequest duplicateAppendFee = fee(examItem("血红蛋白", "130"));
        duplicateAppendFee.setSummary("原小结，建议复查");
        duplicateAppendDept.setFeeItemInfos(Collections.singletonList(duplicateAppendFee));
        OcrModelResult duplicateAppendResult = result();
        duplicateAppendResult.setSummaryMerge(summary("APPEND", "建议复查", null));

        boolean duplicateAppendChanged = merger.merge(duplicateAppendDept, duplicateAppendFee, duplicateAppendResult);

        assertThat(duplicateAppendChanged).isTrue();
        assertThat(duplicateAppendFee.getSummary()).isEqualTo("原小结，建议复查");
        assertThat(duplicateAppendDept.getSummary()).isEqualTo("原小结，建议复查");
        assertThat(duplicateAppendFee.getExamItemInfos().get(0).getExamItemValue())
                .isEqualTo("130；建议复查");

        // 小结与检查结果都已覆盖时，不应再变更。
        OcrModelResult fullyCoveredResult = result();
        fullyCoveredResult.setSummaryMerge(summary("APPEND", "建议复查", null));
        boolean fullyCoveredChanged = merger.merge(duplicateAppendDept, duplicateAppendFee, fullyCoveredResult);
        assertThat(fullyCoveredChanged).isFalse();
        assertThat(duplicateAppendFee.getExamItemInfos().get(0).getExamItemValue())
                .isEqualTo("130；建议复查");

        DeptInfoRequest replaceDept = dept();
        replaceDept.setSummary("科室原小结");
        FeeItemInfoRequest replaceFee = fee(examItem("血红蛋白", "130"));
        replaceFee.setSummary("原小结");
        replaceDept.setFeeItemInfos(Collections.singletonList(replaceFee));
        OcrModelResult replaceResult = result();
        replaceResult.setSummaryMerge(summary("REPLACE", null, "模型小结"));

        boolean replaceChanged = merger.merge(replaceDept, replaceFee, replaceResult);

        assertThat(replaceChanged).isTrue();
        assertThat(replaceFee.getSummary()).isEqualTo("模型小结");
        assertThat(replaceDept.getSummary()).isEqualTo("模型小结");
    }

    @Test
    public void mergeDoesNotModifyBoWhenModelConfidenceIsLow() {
        DeptInfoRequest deptInfo = dept();
        deptInfo.setSummary("科室原小结");
        FeeItemInfoRequest feeItemInfo = fee(examItem("血红蛋白", null));
        feeItemInfo.setSummary("收费项原小结");
        deptInfo.setFeeItemInfos(Collections.singletonList(feeItemInfo));
        OcrModelResult result = result(item("血红蛋白", "130", "g/L", "120-160", "正常"));
        result.setConfidence(0.74);
        result.setSummaryMerge(summary("REPLACE", null, "模型小结"));

        boolean changed = merger.merge(deptInfo, feeItemInfo, result);

        assertThat(changed).isFalse();
        assertThat(feeItemInfo.getExamItemInfos().get(0).getExamItemValue()).isNull();
        assertThat(feeItemInfo.getExamItemInfos().get(0).getUnit()).isNull();
        assertThat(feeItemInfo.getExamItemInfos().get(0).getRangeValue()).isNull();
        assertThat(feeItemInfo.getSummary()).isEqualTo("收费项原小结");
        assertThat(deptInfo.getSummary()).isEqualTo("科室原小结");
    }

    @Test
    public void mergeSummaryUpdatesFeeSummaryThenRebuildsDeptSummary() {
        DeptInfoRequest deptInfo = dept();
        deptInfo.setSummary("科室原小结");
        FeeItemInfoRequest feeItemInfo = fee(examItem("血红蛋白", "130"));
        feeItemInfo.setSummary("收费项原小结");
        FeeItemInfoRequest otherFee = fee(examItem("血小板", "200"));
        otherFee.setFeeItemId("F02");
        otherFee.setFeeItemName("血常规2");
        otherFee.setSummary("收费项原小结");
        deptInfo.setFeeItemInfos(Arrays.asList(feeItemInfo, otherFee));
        OcrModelResult result = result();
        result.setSummaryMerge(summary("APPEND", "临床意义提示", null));

        boolean changed = merger.merge(deptInfo, feeItemInfo, result);

        assertThat(changed).isTrue();
        assertThat(feeItemInfo.getSummary()).isEqualTo("收费项原小结；临床意义提示");
        assertThat(otherFee.getSummary()).isEqualTo("收费项原小结");
        assertThat(deptInfo.getSummary()).isEqualTo("收费项原小结；临床意义提示；收费项原小结");
    }

    @Test
    public void rebuildDeptSummarySkipsBlankAndDeduplicatesFeeSummaries() {
        DeptInfoRequest deptInfo = dept();
        deptInfo.setSummary("旧科室小结");

        FeeItemInfoRequest fee1 = fee(examItem("血红蛋白", "130"));
        fee1.setSummary("骨量减少");
        FeeItemInfoRequest fee2 = fee(examItem("白细胞", "5"));
        fee2.setFeeItemId("F02");
        fee2.setFeeItemName("项目2");
        fee2.setSummary("");
        FeeItemInfoRequest fee3 = fee(examItem("血小板", "200"));
        fee3.setFeeItemId("F03");
        fee3.setFeeItemName("项目3");
        fee3.setSummary("骨量减少");
        FeeItemInfoRequest fee4 = fee(examItem("红细胞", "4"));
        fee4.setFeeItemId("F04");
        fee4.setFeeItemName("项目4");
        fee4.setSummary("建议复查");
        deptInfo.setFeeItemInfos(Arrays.asList(fee1, fee2, fee3, fee4));

        boolean changed = merger.rebuildDeptSummaryFromFeeItems(deptInfo);

        assertThat(changed).isTrue();
        assertThat(deptInfo.getSummary()).isEqualTo("骨量减少；建议复查");
    }

    @Test
    public void mergeAppendsSummaryConclusionToSingleHemodynamicsExamItemValue() {
        DeptInfoRequest deptInfo = dept();
        deptInfo.setDeptName("健康管理中心");
        ExamItemInfoRequest examItem = examItem("血液动力学监测(新)早期动脉硬化检测", null);
        FeeItemInfoRequest feeItemInfo = fee(examItem);
        feeItemInfo.setFeeItemName("血液动力学监测(新)");
        deptInfo.setFeeItemInfos(Collections.singletonList(feeItemInfo));

        OcrModelResult result = result(
                item("右侧baPWV", "1216", "cm/s", null, null),
                item("左侧baPWV", "1180", "cm/s", null, null)
        );
        result.setSummaryMerge(summary("APPEND",
                "与健康的47岁男性相比标准范围内；本次检查结果在正常范围内",
                null));

        boolean changed = merger.merge(deptInfo, feeItemInfo, result);

        assertThat(changed).isTrue();
        assertThat(feeItemInfo.getSummary())
                .isEqualTo("baPWV:与健康的47岁男性相比标准范围内；ABI:本次检查结果在正常范围内");
        assertThat(examItem.getExamItemValue())
                .contains("右侧baPWV：1216")
                .contains("左侧baPWV：1180")
                .contains("baPWV:与健康的47岁男性相比标准范围内")
                .contains("ABI:本次检查结果在正常范围内");
    }

    @Test
    public void mergeFormatsHemodynamicsSummaryByImageOrderWithProjectLabels() {
        DeptInfoRequest deptInfo = dept();
        deptInfo.setDeptName("健康管理中心");
        ExamItemInfoRequest examItem = examItem("血液动力学监测(新)早期动脉硬化检测", null);
        FeeItemInfoRequest feeItemInfo = fee(examItem);
        feeItemInfo.setFeeItemName("血液动力学监测(新)");
        deptInfo.setFeeItemInfos(Collections.singletonList(feeItemInfo));

        OcrModelResult result = result(
                item("右侧baPWV", "1913", "cm/s", null, null),
                item("左侧baPWV", "1818", "cm/s", null, null),
                item("右侧ABI", "1.13", null, null, null),
                item("左侧ABI", "1.19", null, null, null)
        );
        result.setSummaryMerge(summary("APPEND",
                "与健康的67岁男性相比稍硬；本次检查结果在正常范围内",
                null));

        boolean changed = merger.merge(deptInfo, feeItemInfo, result);

        assertThat(changed).isTrue();
        assertThat(feeItemInfo.getSummary())
                .isEqualTo("baPWV:与健康的67岁男性相比稍硬；ABI:本次检查结果在正常范围内");
        assertThat(examItem.getExamItemValue())
                .contains("右侧baPWV：1913")
                .contains("左侧baPWV：1818")
                .contains("右侧ABI：1.13")
                .contains("左侧ABI：1.19")
                .contains("baPWV:与健康的67岁男性相比稍硬")
                .contains("ABI:本次检查结果在正常范围内");
    }

    @Test
    public void mergeFormatsHemodynamicsDiagnosisTextOnlyThroughSummaryToAvoidRawDuplicateConclusions() {
        DeptInfoRequest deptInfo = dept();
        deptInfo.setDeptName("健康管理中心");
        ExamItemInfoRequest examItem = examItem("血液动力学监测(新)早期动脉硬化检测", null);
        FeeItemInfoRequest feeItemInfo = fee(examItem);
        feeItemInfo.setFeeItemName("血液动力学监测(新)");
        deptInfo.setFeeItemInfos(Collections.singletonList(feeItemInfo));

        OcrModelResult result = result(
                item("右侧baPWV", "1245", null, null, "与健康的49岁男性相比标准范围内"),
                item("左侧baPWV", "1189", null, null, "与健康的49岁男性相比标准范围内"),
                item("右侧ABI", "1.00", null, null, "本次检查结果在正常范围内"),
                item("左侧ABI", "1.12", null, null, "本次检查结果在正常范围内")
        );
        result.setSummaryMerge(summary("APPEND",
                "与健康的49岁男性相比标准范围内；本次检查结果在正常范围内",
                null));

        boolean changed = merger.merge(deptInfo, feeItemInfo, result);

        assertThat(changed).isTrue();
        assertThat(feeItemInfo.getSummary())
                .isEqualTo("baPWV:与健康的49岁男性相比标准范围内；ABI:本次检查结果在正常范围内");
        assertThat(examItem.getExamItemValue())
                .isEqualTo("右侧baPWV：1245；左侧baPWV：1189；右侧ABI：1.00；左侧ABI：1.12；"
                        + "baPWV:与健康的49岁男性相比标准范围内；ABI:本次检查结果在正常范围内");
    }

    @Test
    public void mergeKeepsHemodynamicsSummaryOrderWhenModelReturnsAbiBeforeBapwv() {
        DeptInfoRequest deptInfo = dept();
        ExamItemInfoRequest examItem = examItem("血液动力学监测(新)早期动脉硬化检测", null);
        FeeItemInfoRequest feeItemInfo = fee(examItem);
        feeItemInfo.setFeeItemName("血液动力学监测(新)");
        deptInfo.setFeeItemInfos(Collections.singletonList(feeItemInfo));

        OcrModelResult result = result(item("右侧ABI", "1.13", null, null, null));
        result.setSummaryMerge(summary("REPLACE",
                "ABI:本次检查结果在正常范围内；baPWV:与健康的67岁男性相比稍硬",
                "ABI:本次检查结果在正常范围内；baPWV:与健康的67岁男性相比稍硬"));

        boolean changed = merger.merge(deptInfo, feeItemInfo, result);

        assertThat(changed).isTrue();
        assertThat(feeItemInfo.getSummary())
                .isEqualTo("baPWV:与健康的67岁男性相比稍硬；ABI:本次检查结果在正常范围内");
    }

    @Test
    public void mergeDoesNotDuplicateSummaryConclusionOnExamItemValue() {
        DeptInfoRequest deptInfo = dept();
        deptInfo.setDeptName("健康管理中心");
        String conclusion = "baPWV:与健康的47岁男性相比标准范围内；ABI:本次检查结果在正常范围内";
        ExamItemInfoRequest examItem = examItem(
                "血液动力学监测(新)早期动脉硬化检测",
                "右侧baPWV：1216；" + conclusion);
        FeeItemInfoRequest feeItemInfo = fee(examItem);
        feeItemInfo.setFeeItemName("血液动力学监测(新)");
        feeItemInfo.setSummary(conclusion);
        deptInfo.setFeeItemInfos(Collections.singletonList(feeItemInfo));

        OcrModelResult result = result(item("右侧baPWV", "1216", null, null, null));
        result.setSummaryMerge(summary("APPEND", conclusion, null));

        boolean changed = merger.merge(deptInfo, feeItemInfo, result);

        assertThat(changed).isFalse();
        assertThat(examItem.getExamItemValue())
                .isEqualTo("右侧baPWV：1216；" + conclusion);
        assertThat(feeItemInfo.getSummary()).isEqualTo(conclusion);
    }

    @Test
    public void mergeReplaceSummaryAlsoWritesConclusionToSingleExamItemValue() {
        DeptInfoRequest deptInfo = dept();
        ExamItemInfoRequest examItem = examItem("血液动力学监测(新)早期动脉硬化检测", "右侧baPWV：1216");
        FeeItemInfoRequest feeItemInfo = fee(examItem);
        feeItemInfo.setSummary("原小结");
        deptInfo.setFeeItemInfos(Collections.singletonList(feeItemInfo));

        OcrModelResult result = result(item("右侧baPWV", "1216", null, null, null));
        result.setSummaryMerge(summary("REPLACE", "本次检查结果在正常范围内", "本次检查结果在正常范围内"));

        boolean changed = merger.merge(deptInfo, feeItemInfo, result);

        assertThat(changed).isTrue();
        assertThat(feeItemInfo.getSummary()).isEqualTo("本次检查结果在正常范围内");
        assertThat(examItem.getExamItemValue())
                .isEqualTo("右侧baPWV：1216；本次检查结果在正常范围内");
    }

    @Test
    public void painlessGastroscopySegmentMergeKeepsPathologyAfterEndoscopyReplace() {
        // 复现 12:38 时间线：病理 REPLACE -> 胃镜 REPLACE -> 肠镜 APPEND，病理诊断不得被冲掉。
        DeptInfoRequest deptInfo = dept();
        deptInfo.setDeptName("内窥镜室");
        ExamItemInfoRequest examItem = examItem("无痛胃肠镜", "结论见图片内容");
        FeeItemInfoRequest feeItemInfo = fee(examItem);
        feeItemInfo.setFeeItemName("无痛胃肠镜");
        feeItemInfo.setSummary(null);
        deptInfo.setFeeItemInfos(Collections.singletonList(feeItemInfo));

        OcrModelResult pathology = result(item("胃窦", "慢性炎症+", null, null, null));
        pathology.setMatchedRules(Collections.singletonList(pathologyRule("胃窦")));
        pathology.setSummaryMerge(summary(
                "REPLACE",
                "活检部位：胃窦2块；病理诊断：慢性非萎缩性胃窦炎。",
                "活检部位：胃窦2块；病理诊断：慢性非萎缩性胃窦炎。"));
        assertThat(merger.merge(deptInfo, feeItemInfo, pathology)).isTrue();
        assertThat(feeItemInfo.getSummary()).contains("病理诊断：慢性非萎缩性胃窦炎");

        OcrModelResult gastroscopy = result(item(
                "无痛胃肠镜诊断",
                "反流性食管炎（LA-A）；充血渗出性胃炎，胆汁反流，全胃炎胃窦为主(轻度)",
                null, null, null));
        gastroscopy.setMatchedRules(Collections.singletonList(endoscopyRule("无痛胃肠镜诊断")));
        gastroscopy.setSummaryMerge(summary(
                "REPLACE",
                "电子胃十二指肠镜检查：反流性食管炎（LA-A）；充血渗出性胃炎，胆汁反流，全胃炎胃窦为主(轻度)",
                "电子胃十二指肠镜检查：反流性食管炎（LA-A）；充血渗出性胃炎，胆汁反流，全胃炎胃窦为主(轻度)"));
        assertThat(merger.merge(deptInfo, feeItemInfo, gastroscopy)).isTrue();
        assertThat(feeItemInfo.getSummary())
                .contains("电子胃十二指肠镜检查：反流性食管炎（LA-A）")
                .contains("病理诊断：慢性非萎缩性胃窦炎");

        OcrModelResult colonoscopy = result(item("无痛胃肠镜诊断", "结肠、直肠未见异常", null, null, null));
        colonoscopy.setMatchedRules(Collections.singletonList(endoscopyRule("无痛胃肠镜诊断")));
        colonoscopy.setSummaryMerge(summary(
                "APPEND",
                "电子结肠镜检查：结肠、直肠未见异常",
                "电子胃十二指肠镜检查：反流性食管炎（LA-A）；充血渗出性胃炎，胆汁反流，全胃炎胃窦为主(轻度)；电子结肠镜检查：结肠、直肠未见异常"));
        assertThat(merger.merge(deptInfo, feeItemInfo, colonoscopy)).isTrue();
        assertThat(feeItemInfo.getSummary())
                .contains("电子胃十二指肠镜检查")
                .contains("电子结肠镜检查：结肠、直肠未见异常")
                .contains("病理诊断：慢性非萎缩性胃窦炎");
    }

    @Test
    public void nonPainlessGastroscopyStillUsesLegacyReplaceOverwrite() {
        // 策略A：非无痛胃肠镜保持原 REPLACE 整段覆盖语义。
        DeptInfoRequest deptInfo = dept();
        FeeItemInfoRequest feeItemInfo = fee(examItem("T值", "-1.7"));
        feeItemInfo.setFeeItemName("骨密度（新）");
        feeItemInfo.setSummary("旧结论：骨量减少");
        deptInfo.setFeeItemInfos(Collections.singletonList(feeItemInfo));

        OcrModelResult result = result(item("T值", "-1.7", null, null, null));
        result.setSummaryMerge(summary("REPLACE", null, "骨量正常，请注意预防。"));

        boolean changed = merger.merge(deptInfo, feeItemInfo, result);

        assertThat(changed).isTrue();
        assertThat(feeItemInfo.getSummary()).isEqualTo("骨量正常，请注意预防。");
        assertThat(feeItemInfo.getSummary()).doesNotContain("骨量减少");
    }

    @Test
    public void mergeAppendsPathologyDiagnosisToEndoscopyExamItemAndFeeSummary() {
        // 模拟 9605401158：已有内镜结论，病理页再追加“病理诊断”。
        DeptInfoRequest deptInfo = dept();
        deptInfo.setDeptName("内窥镜室");
        ExamItemInfoRequest examItem = examItem(
                "无痛胃肠镜",
                "结论见图片内容；胃窦：慢性炎症±；萎缩+；小凹上皮增生；无痛胃肠镜诊断：非活动性胃炎；无痛胃肠镜诊断：结肠多发憩室");
        FeeItemInfoRequest feeItemInfo = fee(examItem);
        feeItemInfo.setFeeItemName("无痛胃肠镜");
        feeItemInfo.setSummary("电子胃十二指肠镜检查：非活动性胃炎；电子结肠镜检查：结肠多发憩室");
        deptInfo.setFeeItemInfos(Collections.singletonList(feeItemInfo));

        OcrModelResult result = result(item("胃窦", "慢性炎症±；萎缩+；小凹上皮增生", null, null, "病理诊断：慢性萎缩性胃窦炎"));
        result.setMatchedRules(Collections.singletonList(rule("胃窦")));
        result.setSummaryMerge(summary(
                "APPEND",
                "病理诊断：慢性萎缩性胃窦炎",
                "电子胃十二指肠镜检查：非活动性胃炎；电子结肠镜检查：结肠多发憩室；病理诊断：慢性萎缩性胃窦炎"));

        boolean changed = merger.merge(deptInfo, feeItemInfo, result);

        assertThat(changed).isTrue();
        assertThat(feeItemInfo.getSummary())
                .contains("电子胃十二指肠镜检查：非活动性胃炎")
                .contains("电子结肠镜检查：结肠多发憩室")
                .contains("病理诊断：慢性萎缩性胃窦炎");
        assertThat(examItem.getExamItemValue())
                .contains("胃窦：慢性炎症±；萎缩+；小凹上皮增生")
                .contains("无痛胃肠镜诊断：非活动性胃炎")
                .contains("病理诊断：慢性萎缩性胃窦炎");
    }

    @Test
    public void painlessGastroscopyPrependsPathologyExamResultsFromMixedExamItemValue() {
        DeptInfoRequest deptInfo = dept();
        deptInfo.setDeptName("内窥镜室");
        ExamItemInfoRequest examItem = examItem(
                "无痛胃肠镜",
                "结论见图片内容；胃窦：慢性炎症±；+；无痛胃肠镜诊断：非活动性胃炎");
        FeeItemInfoRequest feeItemInfo = fee(examItem);
        feeItemInfo.setFeeItemName("无痛胃肠镜");
        feeItemInfo.setSummary("电子胃十二指肠镜检查：非活动性胃炎；电子结肠镜检查：结肠、直肠未见异常；病理诊断：慢性非萎缩性胃窦炎");
        deptInfo.setFeeItemInfos(Collections.singletonList(feeItemInfo));
        OcrModelResult result = result();
        result.setSummaryMerge(summary("KEEP", null, null));

        boolean changed = merger.merge(deptInfo, feeItemInfo, result);

        assertThat(changed).isTrue();
        assertThat(feeItemInfo.getSummary()).startsWith("胃窦：慢性炎症±；+");
        assertThat(feeItemInfo.getSummary())
                .contains("电子胃十二指肠镜检查：非活动性胃炎")
                .contains("电子结肠镜检查：结肠、直肠未见异常")
                .contains("病理诊断：慢性非萎缩性胃窦炎");
        assertThat(feeItemInfo.getSummary()).doesNotStartWith("无痛胃肠镜诊断");
        assertThat(deptInfo.getSummary()).isEqualTo(feeItemInfo.getSummary());

        assertThat(merger.merge(deptInfo, feeItemInfo, result)).isFalse();
        assertThat(feeItemInfo.getSummary()).containsOnlyOnce("胃窦：慢性炎症±；+");
    }

    @Test
    public void painlessGastroscopyPrependsMultiplePathologyResultsInFixedOrder() {
        DeptInfoRequest deptInfo = dept();
        deptInfo.setDeptName("内窥镜室");
        FeeItemInfoRequest feeItemInfo = fee(
                examItem("胃体", "慢性炎症+"),
                examItem("胃角", "萎缩-"),
                examItem("胃窦", "慢性炎症±；+")
        );
        feeItemInfo.setFeeItemName("无痛胃肠镜");
        feeItemInfo.setSummary("病理诊断：慢性胃炎");
        deptInfo.setFeeItemInfos(Collections.singletonList(feeItemInfo));
        OcrModelResult result = result();
        result.setSummaryMerge(summary("KEEP", null, null));

        boolean changed = merger.merge(deptInfo, feeItemInfo, result);

        assertThat(changed).isTrue();
        assertThat(feeItemInfo.getSummary())
                .startsWith("胃窦：慢性炎症±；+；胃体：慢性炎症+；胃角：萎缩-")
                .contains("病理诊断：慢性胃炎");
    }

    @Test
    public void mergeFillsUnitAndRangeOnlyWhenOriginalFieldsAreEmpty() {
        ExamItemInfoRequest emptyFields = examItem("血红蛋白", null);
        ExamItemInfoRequest existingFields = examItem("白细胞", null);
        existingFields.setUnit("10^9/L");
        existingFields.setRangeValue("4-10");
        FeeItemInfoRequest feeItemInfo = fee(emptyFields, existingFields);
        OcrModelResult result = result(
                item("血红蛋白", "130", "g/L", "120-160", null),
                item("白细胞", "5.2", "个/L", "3.5-9.5", null)
        );

        boolean changed = merger.merge(dept(), feeItemInfo, result);

        assertThat(changed).isTrue();
        assertThat(emptyFields.getUnit()).isEqualTo("g/L");
        assertThat(emptyFields.getRangeValue()).isEqualTo("120-160");
        assertThat(existingFields.getUnit()).isEqualTo("10^9/L");
        assertThat(existingFields.getRangeValue()).isEqualTo("4-10");
    }

    private DeptInfoRequest dept() {
        DeptInfoRequest deptInfo = new DeptInfoRequest();
        deptInfo.setDeptId("D01");
        deptInfo.setDeptName("检验科");
        return deptInfo;
    }

    private FeeItemInfoRequest fee(ExamItemInfoRequest... examItems) {
        FeeItemInfoRequest feeItemInfo = new FeeItemInfoRequest();
        feeItemInfo.setFeeItemId("F01");
        feeItemInfo.setFeeItemName("血常规");
        feeItemInfo.setExamItemInfos(Arrays.asList(examItems));
        return feeItemInfo;
    }

    private ExamItemInfoRequest examItem(String name, String value) {
        ExamItemInfoRequest examItem = new ExamItemInfoRequest();
        examItem.setExamItemName(name);
        examItem.setExamItemValue(value);
        return examItem;
    }

    private OcrModelResult result(OcrExamItemResult... examItems) {
        OcrModelResult result = new OcrModelResult();
        result.setMatched(true);
        result.setConfidence(0.92);
        result.setExamItems(examItems.length == 0 ? Collections.emptyList() : Arrays.asList(examItems));
        return result;
    }

    private OcrExamItemResult item(String name, String resultValue, String unit, String referenceRange, String diagnosisText) {
        OcrExamItemResult item = new OcrExamItemResult();
        item.setExamItemName(name);
        item.setResultValue(resultValue);
        item.setUnit(unit);
        item.setReferenceRange(referenceRange);
        item.setDiagnosisText(diagnosisText);
        item.setConfidence(0.9);
        return item;
    }

    private OcrExtractionRule rule(String examItemName) {
        OcrExtractionRule rule = new OcrExtractionRule();
        rule.setExamItemName(examItemName);
        return rule;
    }

    private OcrExtractionRule pathologyRule(String examItemName) {
        OcrExtractionRule rule = rule(examItemName);
        rule.setImageName("消化疾病研究所病理");
        return rule;
    }

    private OcrExtractionRule endoscopyRule(String examItemName) {
        OcrExtractionRule rule = rule(examItemName);
        rule.setImageName("电子内镜检查报告单");
        return rule;
    }

    private OcrSummaryMerge summary(String action, String appendText, String mergedSummary) {
        OcrSummaryMerge summary = new OcrSummaryMerge();
        summary.setAction(action);
        summary.setAppendText(appendText);
        summary.setMergedSummary(mergedSummary);
        return summary;
    }
}
