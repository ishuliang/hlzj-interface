package com.hjk.init.hems.hemsinterface.util;

import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientExamItem;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientFeeItem;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

public class RenjiGeneticSummaryFilterTest {

    private static final String REAL_APOE_STRUCTURED_SUMMARY = "(1)ApoE2 (526 C>T)阳性 CC (2)ApoE4 (388 T>C)阳性 TT (3)ApoE基因型阳性 E3/E3";
    private static final String REAL_LONG_SUMMARY = "1111111111111我将要测试一个很长的小结qqqqqqqqqqqq钱钱钱钱钱钱钱钱钱钱钱钱钱钱钱钱钱钱钱";

    /** 数据库真实行：ID_PatientFeeItem=76458，ApoE2=CC，ApoE4=TT，ApoE基因型=E3/E3。 */
    @Test
    public void apoeStructuredSummary_allExcludedSegments_removed() {
        List<VocaPatientFeeItem> result = filter(
                fee("人类ApoE基因检测", REAL_APOE_STRUCTURED_SUMMARY),
                exam("ApoE2 (526 C>T)", "CC"),
                exam("ApoE4 (388 T>C)", "TT"),
                exam("ApoE基因型", "E3/E3")
        );

        assertTrue(result.isEmpty());
    }

    /** 数据库真实组合：ID_PatientFeeItem=73980，ApoE2=CT，ApoE4=TT，ApoE基因型=E2/E3。 */
    @Test
    public void apoeLongSummary_excludedGenotypeWithoutStructuredSegments_removed() {
        List<VocaPatientFeeItem> result = filter(
                fee("人类ApoE基因检测", REAL_LONG_SUMMARY),
                exam("ApoE2 (526 C>T)", "CT"),
                exam("ApoE4 (388 T>C)", "TT"),
                exam("ApoE基因型", "E2/E3")
        );

        assertEquals(1, result.size());
        assertEquals(REAL_LONG_SUMMARY, result.get(0).getSummary());
    }

    /** 数据库真实组合：ID_PatientFeeItem=73713，ApoE2=CC，ApoE4=TC，ApoE基因型=E3/E4。 */
    @Test
    public void apoeLongSummary_e3e4KeepsNonStructuredLongSummary() {
        List<VocaPatientFeeItem> result = filter(
                fee("人类ApoE基因检测", REAL_LONG_SUMMARY),
                exam("ApoE2 (526 C>T)", "CC"),
                exam("ApoE4 (388 T>C)", "TC"),
                exam("ApoE基因型", "E3/E4")
        );

        assertEquals(1, result.size());
        assertEquals(REAL_LONG_SUMMARY, result.get(0).getSummary());
    }

    /** 数据库真实组合：ID_PatientFeeItem=73016，ApoE2=TT，ApoE4=TT，ApoE基因型=E2/E2。 */
    @Test
    public void apoeLongSummary_e2e2KeepsNonStructuredLongSummary() {
        List<VocaPatientFeeItem> result = filter(
                fee("人类ApoE基因检测", REAL_LONG_SUMMARY),
                exam("ApoE2 (526 C>T)", "TT"),
                exam("ApoE4 (388 T>C)", "TT"),
                exam("ApoE基因型", "E2/E2")
        );

        assertEquals(1, result.size());
        assertEquals(REAL_LONG_SUMMARY, result.get(0).getSummary());
    }

    /** 数据库真实组合：ID_PatientFeeItem=66760，ApoE2=CT，ApoE4=TC，ApoE基因型=E2/E4。 */
    @Test
    public void apoeStructuredSummary_e2e4KeepsGenotypeSegmentOnly() {
        List<VocaPatientFeeItem> result = filter(
                fee("人类ApoE基因检测", "(1)ApoE2 (526 C>T)阳性 CT (2)ApoE4 (388 T>C)阳性 TC (3)ApoE基因型阳性 E2/E4"),
                exam("ApoE2 (526 C>T)", "CT"),
                exam("ApoE4 (388 T>C)", "TC"),
                exam("ApoE基因型", "E2/E4")
        );

        assertEquals(1, result.size());
        assertEquals("(3)ApoE基因型阳性 E2/E4", result.get(0).getSummary());
    }

    /** 数据库真实组合：ID_PatientFeeItem=72947，MTHFR=CC。 */
    @Test
    public void mthfrCc_removesFeeItemSummary() {
        List<VocaPatientFeeItem> result = filter(
                fee("人类MTHFR基因检测", REAL_LONG_SUMMARY),
                exam("MTHFR (677C>T)", "CC")
        );

        assertTrue(result.isEmpty());
    }

    /** 数据库真实组合：ID_PatientFeeItem=73986，MTHFR=CT。 */
    @Test
    public void mthfrCt_keepsFeeItemSummary() {
        List<VocaPatientFeeItem> result = filter(
                fee("人类MTHFR基因检测", REAL_LONG_SUMMARY),
                exam("MTHFR (677C>T)", "CT")
        );

        assertEquals(1, result.size());
        assertEquals(REAL_LONG_SUMMARY, result.get(0).getSummary());
    }

    /** 数据库真实组合：ID_PatientFeeItem=72768，MTHFR=TT。 */
    @Test
    public void mthfrTt_keepsFeeItemSummary() {
        List<VocaPatientFeeItem> result = filter(
                fee("人类MTHFR基因检测", REAL_LONG_SUMMARY),
                exam("MTHFR (677C>T)", "TT")
        );

        assertEquals(1, result.size());
        assertEquals(REAL_LONG_SUMMARY, result.get(0).getSummary());
    }

    /** 数据库真实行：ID_PatientFeeItem=73992，ALDH2=结论见图片内容。 */
    @Test
    public void aldh2ImageConclusion_keepsFeeItemSummary() {
        List<VocaPatientFeeItem> result = filter(
                fee("(★自费)人类ALDH2基因检测", REAL_LONG_SUMMARY),
                exam("(★自费)人类ALDH2基因检测", "结论见图片内容")
        );

        assertEquals(1, result.size());
        assertEquals(REAL_LONG_SUMMARY, result.get(0).getSummary());
    }

    /** 需求兼容：MTHFR 真实规则值 CC，同时兼容上游 C/C型 写法。 */
    @Test
    public void mthfrSlashTypeCc_removesFeeItemSummary() {
        List<VocaPatientFeeItem> result = filter(
                fee("人类MTHFR基因检测", REAL_LONG_SUMMARY),
                exam("MTHFR (677C>T)", "C/C型")
        );

        assertTrue(result.isEmpty());
    }

    private List<VocaPatientFeeItem> filter(VocaPatientFeeItem feeItem, VocaPatientExamItem... examItems) {
        return RenjiGeneticSummaryFilter.filter(Arrays.asList(feeItem), Arrays.asList(examItems));
    }

    private VocaPatientFeeItem fee(String feeItemName, String summary) {
        VocaPatientFeeItem feeItem = new VocaPatientFeeItem();
        feeItem.setFeeItemName(feeItemName);
        feeItem.setSummary(summary);
        return feeItem;
    }

    private VocaPatientExamItem exam(String examItemName, String examItemValue) {
        VocaPatientExamItem examItem = new VocaPatientExamItem();
        examItem.setExamItemName(examItemName);
        examItem.setExamItemValue(examItemValue);
        return examItem;
    }
}
