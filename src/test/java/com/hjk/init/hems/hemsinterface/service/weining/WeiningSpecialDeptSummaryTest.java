package com.hjk.init.hems.hemsinterface.service.weining;

import com.hjk.init.hems.hemsinterface.domain.bo.ExaminationFormDepartImportBO;
import com.hjk.init.hems.hemsinterface.domain.bo.ExaminationFormFeeItemImportBO;
import com.hjk.init.hems.hemsinterface.domain.bo.ExaminationFormItemImportBO;
import com.hjk.init.hems.hemsinterface.service.SysConfigService;
import com.hjk.init.hems.hemsinterface.service.weining.impl.ExamDataServiceImpl;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mockito;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.when;

/**
 * 卫宁 SpecialDeptSummary：空科室/空收费项小结用检查项结果补全。
 */
public class WeiningSpecialDeptSummaryTest {

    private ExamDataServiceImpl service;
    private SysConfigService sysConfigService;
    private Method applyMethod;

    @Before
    public void setUp() throws Exception {
        service = new ExamDataServiceImpl();
        sysConfigService = Mockito.mock(SysConfigService.class);
        setField(service, "sysConfigService", sysConfigService);
        applyMethod = ExamDataServiceImpl.class.getDeclaredMethod(
                "applySpecialDeptSummary", ExaminationFormDepartImportBO.class);
        applyMethod.setAccessible(true);
    }

    @Test
    public void shouldFillBlankFeeAndDepartSummaryFromExamItems() throws Exception {
        when(sysConfigService.getConfigValue("SpecialDeptSummary")).thenReturn("B超,放射科");

        ExaminationFormItemImportBO examItem = examItem("结论A", null, null);
        ExaminationFormFeeItemImportBO fee = feeItem("B超（前列腺）", null, Collections.singletonList(examItem));
        ExaminationFormDepartImportBO depart = depart("B超", null, Collections.singletonList(fee));

        applyMethod.invoke(service, depart);

        assertEquals("结论A", fee.getSummary());
        assertEquals("结论A", depart.getDepartmentSummary());
    }

    @Test
    public void shouldNotOverwriteExistingFeeOrDepartSummary() throws Exception {
        when(sysConfigService.getConfigValue("SpecialDeptSummary")).thenReturn("B超");

        ExaminationFormItemImportBO examItem = examItem("新拼出来的", null, null);
        ExaminationFormFeeItemImportBO fee = feeItem("B超（前列腺）", "已有收费项小结", Collections.singletonList(examItem));
        ExaminationFormDepartImportBO depart = depart("B超", "已有科室小结", Collections.singletonList(fee));

        applyMethod.invoke(service, depart);

        assertEquals("已有收费项小结", fee.getSummary());
        assertEquals("已有科室小结", depart.getDepartmentSummary());
    }

    @Test
    public void shouldBuildFeeSummaryPerFeeAndAggregateDepartFromFees() throws Exception {
        when(sysConfigService.getConfigValue("SpecialDeptSummary")).thenReturn("B超");

        ExaminationFormFeeItemImportBO fee1 = feeItem("B超肝胆", null, Arrays.asList(
                examItem("脂肪肝", null, null),
                examItem("脂肪肝", null, null), // 同 fee 内去重
                examItem("胆囊壁毛糙", null, null)
        ));
        ExaminationFormFeeItemImportBO fee2 = feeItem("B超前列腺", null, Collections.singletonList(
                examItem("前列腺增大伴钙化", null, null)
        ));
        ExaminationFormDepartImportBO depart = depart("B超", null, Arrays.asList(fee1, fee2));

        applyMethod.invoke(service, depart);

        assertEquals("脂肪肝\n胆囊壁毛糙", fee1.getSummary());
        assertEquals("前列腺增大伴钙化", fee2.getSummary());
        assertEquals("脂肪肝\n胆囊壁毛糙\n前列腺增大伴钙化", depart.getDepartmentSummary());
    }

    @Test
    public void shouldPreferItemCheckResultThenRangeThenExamItemValue() throws Exception {
        when(sysConfigService.getConfigValue("SpecialDeptSummary")).thenReturn("B超");

        ExaminationFormItemImportBO withCheckResult = examItem("value", "range", "checkResult优先");
        ExaminationFormItemImportBO withRangeOnly = examItem("value", "range回退", null);
        ExaminationFormItemImportBO withValueOnly = examItem("value兜底", null, null);
        ExaminationFormFeeItemImportBO fee = feeItem("fee", null, Arrays.asList(
                withCheckResult, withRangeOnly, withValueOnly));
        ExaminationFormDepartImportBO depart = depart("B超", null, Collections.singletonList(fee));

        applyMethod.invoke(service, depart);

        assertEquals("checkResult优先\nrange回退\nvalue兜底", fee.getSummary());
        assertEquals(fee.getSummary(), depart.getDepartmentSummary());
    }

    @Test
    public void shouldSkipWhenDeptNotInConfig() throws Exception {
        when(sysConfigService.getConfigValue("SpecialDeptSummary")).thenReturn("放射科");

        ExaminationFormFeeItemImportBO fee = feeItem("B超（前列腺）", null,
                Collections.singletonList(examItem("脂肪肝", null, null)));
        ExaminationFormDepartImportBO depart = depart("B超", null, Collections.singletonList(fee));

        applyMethod.invoke(service, depart);

        assertNull(fee.getSummary());
        assertNull(depart.getDepartmentSummary());
    }

    @Test
    public void shouldTrimConfigNamesWhenMatching() throws Exception {
        when(sysConfigService.getConfigValue("SpecialDeptSummary")).thenReturn(" B超 , 放射科 ");

        ExaminationFormFeeItemImportBO fee = feeItem("B超（前列腺）", null,
                Collections.singletonList(examItem("脂肪肝", null, null)));
        ExaminationFormDepartImportBO depart = depart("B超", null, Collections.singletonList(fee));

        applyMethod.invoke(service, depart);

        assertEquals("脂肪肝", fee.getSummary());
        assertEquals("脂肪肝", depart.getDepartmentSummary());
    }

    @Test
    public void shouldKeepMultiLineExamItemValueAsOneSegment() throws Exception {
        when(sysConfigService.getConfigValue("SpecialDeptSummary")).thenReturn("B超");

        String multiLine = "脂肪肝\r\n\r\n胆囊壁毛糙\r\n\r\n前列腺增大伴钙化";
        ExaminationFormFeeItemImportBO fee = feeItem("B超（前列腺）", null,
                Collections.singletonList(examItem(multiLine, multiLine, multiLine)));
        ExaminationFormDepartImportBO depart = depart("B超", null, Collections.singletonList(fee));

        applyMethod.invoke(service, depart);

        assertEquals(multiLine, fee.getSummary());
        assertEquals(multiLine, depart.getDepartmentSummary());
    }

    @Test
    public void sourceShouldWireApplySpecialDeptSummaryOnAllDepartSavePaths() throws Exception {
        String source = read("src/main/java/com/hjk/init/hems/hemsinterface/service/weining/impl/ExamDataServiceImpl.java");

        assertTrue("should define applySpecialDeptSummary",
                source.contains("private void applySpecialDeptSummary(ExaminationFormDepartImportBO departImportBO)"));
        assertTrue("should define buildFeeItemSummary",
                source.contains("private String buildFeeItemSummary(ExaminationFormFeeItemImportBO feeItem)"));
        assertTrue("saveDepart should call applySpecialDeptSummary",
                source.contains("applySpecialDeptSummary(examinationFormDepartImportBO)"));
        assertTrue("updateDepart should call applySpecialDeptSummary",
                source.contains("applySpecialDeptSummary(demonstrationHospitalDepartment)"));
        assertTrue("saveSingleDepart should persist processed departmentSummary",
                source.contains("vocapatientdepart.setSummary(departmentSummary)"));
        assertTrue("should use LinkedHashSet to keep order",
                source.contains("new LinkedHashSet<>()"));
        assertTrue("should only fill blank fee summary",
                source.contains("if (StrUtil.isNotBlank(feeItem.getSummary()))"));
        assertTrue("should only fill blank depart summary",
                source.contains("if (StrUtil.isBlank(departImportBO.getDepartmentSummary()))"));
    }

    private static ExaminationFormDepartImportBO depart(String name, String summary,
                                                        List<ExaminationFormFeeItemImportBO> fees) {
        ExaminationFormDepartImportBO depart = new ExaminationFormDepartImportBO();
        depart.setDepartmentName(name);
        depart.setDepartmentSummary(summary);
        depart.setExaminationFormFeeItemImportBOList(new ArrayList<>(fees));
        return depart;
    }

    private static ExaminationFormFeeItemImportBO feeItem(String name, String summary,
                                                          List<ExaminationFormItemImportBO> items) {
        ExaminationFormFeeItemImportBO fee = new ExaminationFormFeeItemImportBO();
        fee.setFeeItemName(name);
        fee.setSummary(summary);
        fee.setExaminationItemList(new ArrayList<>(items));
        return fee;
    }

    private static ExaminationFormItemImportBO examItem(String value, String range, String checkResult) {
        ExaminationFormItemImportBO item = new ExaminationFormItemImportBO();
        item.setItemName("item");
        item.setExamItemValue(value);
        item.setRangeValue(range);
        item.setItemCheckResult(checkResult);
        return item;
    }

    private static void setField(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static String read(String path) throws Exception {
        return new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
    }
}
