package com.hjk.init.hems.hemsinterface.service.weining;

import com.hjk.init.hems.hemsinterface.domain.bo.ExamItemCheckUrl;
import com.hjk.init.hems.hemsinterface.domain.bo.ExaminationFormDepartImportBO;
import com.hjk.init.hems.hemsinterface.domain.bo.ExaminationFormFeeItemImportBO;
import com.hjk.init.hems.hemsinterface.domain.bo.ExaminationFormItemImportBO;
import com.hjk.init.hems.hemsinterface.exceptions.MyBusinessException;
import com.hjk.init.hems.hemsinterface.service.weining.impl.ExamDataServiceImpl;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * 卫宁 PACS：多个收费项下仅一个相同检查项且 examItemView 相同，入库前合并为一个收费项。
 */
public class WeiningPacsFeeItemMergeTest {

    private ExamDataServiceImpl service;
    private Method mergeMethod;

    @Before
    public void setUp() throws Exception {
        service = new ExamDataServiceImpl();
        mergeMethod = ExamDataServiceImpl.class.getDeclaredMethod(
                "mergePacsSingleExamFeeItems", String.class, ExaminationFormDepartImportBO.class);
        mergeMethod.setAccessible(true);
    }

    @Test
    public void shouldMergeSamePacsSingleExamFeeItemsAndMergeUrls() throws Exception {
        ExaminationFormItemImportBO firstExam = examItem("胸部CT", "双肺纹理增多", urls("url1", "url2"));
        ExaminationFormItemImportBO secondExam = examItem(" 胸部CT ", " 双肺纹理增多 ", urls("url2", "url3", ""));
        ExaminationFormFeeItemImportBO firstFee = feeItem("F001", "胸部CT", "第一条小结", firstExam);
        ExaminationFormFeeItemImportBO secondFee = feeItem("F002", "胸部CT ", "第二条小结", secondExam);
        ExaminationFormFeeItemImportBO otherFee = feeItem("F003", "DR", "其他小结", examItem("DR", "未见异常", urls("url4")));
        ExaminationFormDepartImportBO depart = pacsDepart(Arrays.asList(firstFee, secondFee, otherFee));

        invokeMerge("P001", depart);

        List<ExaminationFormFeeItemImportBO> mergedFees = depart.getExaminationFormFeeItemImportBOList();
        assertEquals(2, mergedFees.size());

        ExaminationFormFeeItemImportBO mergedFee = mergedFees.get(0);
        assertSame("合并后应沿用第一条收费项对象，避免影响其他字段", firstFee, mergedFee);
        assertEquals("胸部CT", mergedFee.getFeeItemName());
        assertEquals("XBCT", mergedFee.getFeeItemCode());
        assertEquals("F001,F002", mergedFee.getFeeGroups());
        assertEquals("第一条小结", mergedFee.getSummary());
        assertEquals(1, mergedFee.getExaminationItemList().size());
        assertSame(firstExam, mergedFee.getExaminationItemList().get(0));
        assertEquals("ITEM-胸部CT", mergedFee.getExaminationItemList().get(0).getItemCode());

        List<ExamItemCheckUrl> mergedUrls = mergedFee.getExaminationItemList().get(0).getExamItemCheckUrls();
        assertEquals(3, mergedUrls.size());
        assertEquals("url1", mergedUrls.get(0).getExamCheckFileUrl());
        assertEquals("url2", mergedUrls.get(1).getExamCheckFileUrl());
        assertEquals("url3", mergedUrls.get(2).getExamCheckFileUrl());

        assertSame(otherFee, mergedFees.get(1));
    }

    @Test
    public void shouldNotMergeNonPacsDepartment() throws Exception {
        ExaminationFormFeeItemImportBO firstFee = feeItem("F001", "胸部CT平扫", null,
                examItem("胸部CT", "双肺纹理增多", urls("url1")));
        ExaminationFormFeeItemImportBO secondFee = feeItem("F002", "肺部CT", null,
                examItem("胸部CT", "双肺纹理增多", urls("url2")));
        ExaminationFormDepartImportBO depart = depart("LIS", Arrays.asList(firstFee, secondFee));

        invokeMerge("P001", depart);

        assertEquals(2, depart.getExaminationFormFeeItemImportBOList().size());
        assertSame(firstFee, depart.getExaminationFormFeeItemImportBOList().get(0));
        assertSame(secondFee, depart.getExaminationFormFeeItemImportBOList().get(1));
    }

    @Test
    public void shouldMergeByExamItemValueWhenExamViewBlank() throws Exception {
        ExaminationFormFeeItemImportBO firstFee = feeItem("F001", "甲状腺彩超", null,
                examItem("甲状腺彩超;B超(肾);乳房彩超;B超（肝、胆、脾、胰）", "", "双乳房小叶增生", urls("url1")));
        ExaminationFormFeeItemImportBO secondFee = feeItem("F002", "甲状腺彩超", null,
                examItem("甲状腺彩超;B超(肾);乳房彩超;B超（肝、胆、脾、胰）", "", "双乳房小叶增生", urls("url2")));
        ExaminationFormFeeItemImportBO thirdFee = feeItem("F003", "甲状腺彩超", null,
                examItem("甲状腺彩超;B超(肾);乳房彩超;B超（肝、胆、脾、胰）", "", "双乳房小叶增生", urls("url3")));
        ExaminationFormFeeItemImportBO fourthFee = feeItem("F004", "甲状腺彩超", null,
                examItem("甲状腺彩超;B超(肾);乳房彩超;B超（肝、胆、脾、胰）", "", "双乳房小叶增生", urls("url4")));
        ExaminationFormDepartImportBO depart = pacsDepart(Arrays.asList(firstFee, secondFee, thirdFee, fourthFee));

        invokeMerge("P001", depart);

        List<ExaminationFormFeeItemImportBO> mergedFees = depart.getExaminationFormFeeItemImportBOList();
        assertEquals(1, mergedFees.size());
        assertSame(firstFee, mergedFees.get(0));
        assertEquals("甲状腺彩超;B超(肾);乳房彩超;B超（肝、胆、脾、胰）", mergedFees.get(0).getFeeItemName());
        assertEquals("JZXCCBCSRF", mergedFees.get(0).getFeeItemCode());
        assertEquals("F001,F002,F003,F004", mergedFees.get(0).getFeeGroups());
        assertEquals(4, mergedFees.get(0).getExaminationItemList().get(0).getExamItemCheckUrls().size());
    }

    @Test
    public void shouldNotMergeWhenPacsResultBlankOrFeeHasMultipleExamItems() throws Exception {
        ExaminationFormFeeItemImportBO blankResultFee1 = feeItem("F001", "收费项1", null,
                examItem("胸部CT", "", "", urls("url1")));
        ExaminationFormFeeItemImportBO blankResultFee2 = feeItem("F002", "收费项2", null,
                examItem("胸部CT", "", "", urls("url2")));

        ExaminationFormFeeItemImportBO multiExamFee = feeItem("F003", "收费项3", null,
                examItem("胸部CT", "双肺纹理增多", urls("url3")));
        multiExamFee.getExaminationItemList().add(examItem("胸部CT", "双肺纹理增多", urls("url4")));
        ExaminationFormFeeItemImportBO singleFee = feeItem("F004", "收费项4", null,
                examItem("胸部CT", "双肺纹理增多", urls("url5")));
        ExaminationFormDepartImportBO depart = pacsDepart(Arrays.asList(blankResultFee1, blankResultFee2, multiExamFee, singleFee));

        invokeMerge("P001", depart);

        assertEquals(4, depart.getExaminationFormFeeItemImportBOList().size());
    }

    @Test
    public void sourceShouldMergePacsFeeItemsAfterRepeatDepartMerge() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/hjk/init/hems/hemsinterface/service/weining/impl/ExamDataServiceImpl.java")), StandardCharsets.UTF_8);
        String saveDepartBody = source.substring(source.indexOf("public Set<Integer> saveDepart"),
                source.indexOf("private void applySpecialDeptSummary"));
        String updateDepartBody = source.substring(source.indexOf("private void updateDepart"),
                source.indexOf("private List<ExaminationFormDepartImportBO> repeatDepartMerge"));

        assertTrue(saveDepartBody.indexOf("mergePacsSingleExamFeeItems(examinationFormImportBO.getPatientCode(), departImportBO)")
                > saveDepartBody.indexOf("repeatDepartMerge(hospitalDepartmentList)"));
        assertTrue(updateDepartBody.indexOf("mergePacsSingleExamFeeItems(examinationFormImportBO.getPatientCode(), departImportBO)")
                > updateDepartBody.indexOf("repeatDepartMerge(hospitalDepartmentList)"));
    }

    @Test
    public void shouldThrowWhenMergedFeeItemNameCannotGenerateEnglishCode() throws Exception {
        ExaminationFormFeeItemImportBO firstFee = feeItem("F001", "收费项1", null,
                examItem("---\r\n\t", "双肺纹理增多", urls("url1")));
        ExaminationFormFeeItemImportBO secondFee = feeItem("F002", "收费项1", null,
                examItem("---", "双肺纹理增多", urls("url2")));
        ExaminationFormDepartImportBO depart = pacsDepart(Arrays.asList(firstFee, secondFee));

        try {
            invokeMerge("P001", depart);
        } catch (InvocationTargetException e) {
            assertNotNull(e.getCause());
            assertEquals(MyBusinessException.class, e.getCause().getClass());
            return;
        }
        throw new AssertionError("应在生成英文编码为空时中断当前体检人录入");
    }

    private void invokeMerge(String patientCode, ExaminationFormDepartImportBO depart) throws Exception {
        mergeMethod.invoke(service, patientCode, depart);
    }

    private static ExaminationFormDepartImportBO pacsDepart(List<ExaminationFormFeeItemImportBO> fees) {
        return depart("PACS", fees);
    }

    private static ExaminationFormDepartImportBO depart(String type, List<ExaminationFormFeeItemImportBO> fees) {
        ExaminationFormDepartImportBO depart = new ExaminationFormDepartImportBO();
        depart.setDepartmentType(type);
        depart.setDepartmentName("放射科");
        depart.setExaminationFormFeeItemImportBOList(new ArrayList<>(fees));
        return depart;
    }

    private static ExaminationFormFeeItemImportBO feeItem(String code, String name, String summary,
                                                          ExaminationFormItemImportBO examItem) {
        ExaminationFormFeeItemImportBO feeItem = new ExaminationFormFeeItemImportBO();
        feeItem.setFeeItemCode(code);
        feeItem.setFeeItemName(name);
        feeItem.setSummary(summary);
        feeItem.setExaminationItemList(new ArrayList<>(Collections.singletonList(examItem)));
        return feeItem;
    }

    private static ExaminationFormItemImportBO examItem(String name, String view, List<ExamItemCheckUrl> urls) {
        return examItem(name, view, null, urls);
    }

    private static ExaminationFormItemImportBO examItem(String name, String view, String value, List<ExamItemCheckUrl> urls) {
        ExaminationFormItemImportBO examItem = new ExaminationFormItemImportBO();
        examItem.setItemCode("ITEM-" + name);
        examItem.setItemName(name);
        examItem.setItemImageDesc(view);
        examItem.setExamItemValue(value);
        examItem.setExamItemCheckUrls(urls);
        return examItem;
    }

    private static List<ExamItemCheckUrl> urls(String... values) {
        List<ExamItemCheckUrl> urls = new ArrayList<>();
        for (String value : values) {
            ExamItemCheckUrl url = new ExamItemCheckUrl();
            url.setExamCheckFileUrl(value);
            urls.add(url);
        }
        return urls;
    }
}
