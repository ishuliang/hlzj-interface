package com.hjk.init.hems.hemsinterface.service.zhenlang;

import com.alibaba.fastjson.JSON;
import com.hjk.init.hems.hemsinterface.domain.bo.*;
import com.hjk.init.hems.hemsinterface.domain.tr.DictDepart;
import com.hjk.init.hems.hemsinterface.domain.tr.DictExamItem;
import com.hjk.init.hems.hemsinterface.domain.tr.DictFeeItem;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientExamItem;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientExamItemPicture;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientExamItemSign;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientFeeItem;
import com.hjk.init.hems.hemsinterface.domain.tr.SysCodeType;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictDepartMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictFeeExamMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictFeeItemMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictExamItemMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.SysCodeTypeMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocaPatientExamItemMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocaPatientExamItemPictureConvertMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocaPatientExamItemPictureMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocaPatientExamItemSignMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocaPatientFeeItemMapper;
import com.hjk.init.hems.hemsinterface.service.SysConfigService;
import com.hjk.init.hems.hemsinterface.service.zhenlang.impl.ExamDataServiceImpl;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;
import org.yaml.snakeyaml.Yaml;
import tk.mybatis.mapper.entity.Config;
import tk.mybatis.mapper.entity.Example;
import tk.mybatis.mapper.mapperhelper.EntityHelper;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

public class ZhenlangHealthCenterImportTest {
    private ExamDataServiceImpl service;
    private DictExamItemMapper examMapper;
    private DictDepartMapper departMapper;
    private VocaPatientExamItemSignMapper signMapper;
    private VocaPatientExamItemPictureMapper pictureMapper;

    @Before
    public void setUp() {
        EntityHelper.initEntityNameMap(SysCodeType.class, new Config());
        EntityHelper.initEntityNameMap(DictExamItem.class, new Config());
        SysCodeTypeMapper codeMapper = mock(SysCodeTypeMapper.class);
        examMapper = mock(DictExamItemMapper.class);
        departMapper = mock(DictDepartMapper.class);
        signMapper = mock(VocaPatientExamItemSignMapper.class);
        pictureMapper = mock(VocaPatientExamItemPictureMapper.class);
        when(codeMapper.selectByExample(any(Example.class))).thenReturn(Collections.emptyList());
        when(examMapper.selectByExample(any(Example.class))).thenReturn(Collections.emptyList());
        service = new ExamDataServiceImpl();
        ReflectionTestUtils.setField(service, "sysCodeTypeMapper", codeMapper);
        ReflectionTestUtils.setField(service, "dictExamItemMapper", examMapper);
        ReflectionTestUtils.setField(service, "dictdepartMapper", departMapper);
        ReflectionTestUtils.setField(service, "vocaPatientExamItemSignMapper", signMapper);
        ReflectionTestUtils.setField(service, "vocaPatientExamItemPictureMapper", pictureMapper);
        ReflectionTestUtils.setField(service, "vocaPatientExamItemPictureConvertMapper", mock(VocaPatientExamItemPictureConvertMapper.class));
        ReflectionTestUtils.setField(service, "sysConfigService", mock(SysConfigService.class));
    }

    @Test
    public void hospitalApiShouldMatchVerifiedSiteEndpoint() throws Exception {
        try (InputStream stream = getClass().getResourceAsStream("/application-deyangshirenmin.yml")) {
            assertNotNull(stream);
            Map<?, ?> configuration = new Yaml().load(stream);
            Map<?, ?> hospital = (Map<?, ?>) configuration.get("hospital");
            Map<?, ?> api = (Map<?, ?>) hospital.get("api");
            assertEquals("http://192.168.30.99:9000", api.get("url"));
            assertEquals("http://10.255.12.98", api.get("file-url"));
        }
    }

    @Test
    public void existingItemSummaryColumnShouldBeMapped() {
        EntityHelper.initEntityNameMap(VocaPatientExamItem.class, new Config());
        assertTrue(EntityHelper.getColumns(VocaPatientExamItem.class).stream().anyMatch(column ->
                "conclusion".equals(column.getProperty()) && "conclusion".equalsIgnoreCase(column.getColumn())));
    }

    @Test
    public void healthCenterShouldPreserveRawValuesAndSourceDepartmentSummary() throws Exception {
        DeptInfoRequest source = sourceDepartment();
        maintainedDepartment(source, "OTHER");
        ExaminationFormDepartImportBO actual = convert(source);
        assertEquals("PACS", actual.getDepartmentType());
        assertEquals("PACS", source.getDepartType());
        assertEquals(source.getSummary(), actual.getDepartmentSummary());
        assertEquals(8, actual.getExaminationFormFeeItemImportBOList().size());
        int itemCount = 0;
        for (int i = 0; i < source.getFeeItemInfos().size(); i++) {
            FeeItemInfoRequest expectedFee = source.getFeeItemInfos().get(i);
            ExaminationFormFeeItemImportBO actualFee = actual.getExaminationFormFeeItemImportBOList().get(i);
            if (expectedFee.getExamItemInfos().isEmpty()) {
                assertNull(actualFee.getSummary());
                assertNull(actualFee.getExaminationItemList());
                continue;
            }
            assertEquals(expectedFee.getExamItemInfos().get(0).getExamItemSummary().trim(), actualFee.getSummary());
            for (int j = 0; j < expectedFee.getExamItemInfos().size(); j++) {
                ExamItemInfoRequest expected = expectedFee.getExamItemInfos().get(j);
                ExaminationFormItemImportBO item = actualFee.getExaminationItemList().get(j);
                assertEquals(expected.getExamItemValue(), item.getExamItemValue());
                assertEquals(expected.getExamItemSummary(), item.getExamItemSummary());
                assertEquals(expected.getExamItemValue(), item.getItemImageDesc());
                assertEquals(expected.getExamItemCheckUrls().size(), item.getExamItemCheckUrls().size());
                if (!expected.getExamItemCheckUrls().isEmpty()) {
                    assertEquals(expected.getExamItemCheckUrls().get(0).getExamCheckFileUrl(),
                            item.getExamItemCheckUrls().get(0).getExamCheckFileUrl());
                }
                itemCount++;
            }
        }
        assertEquals(22, itemCount);
    }

    @Test
    public void feeSummaryShouldPreferExplicitValueAndDeduplicateWithinEachFee() {
        DeptInfoRequest source = department("ordinary-other", "普通检查科", "PACS");
        maintainedDepartment(source, "OTHER");
        FeeItemInfoRequest first = fee("a", "第一收费项", item("1", "1", "  小结A\r\n"),
                item("2", "2", "小结A\n"), item("3", "3", "小结B"));
        FeeItemInfoRequest second = fee("b", "第二收费项", item("4", "4", "小结A"));
        FeeItemInfoRequest explicit = fee("c", "第三收费项", item("5", "5", "子项小结"));
        explicit.setSummary("收费项明确小结");
        FeeItemInfoRequest blank = fee("d", "第四收费项", item("6", "6", "空白收费项的子项小结"));
        blank.setSummary("  \r\n");
        source.setFeeItemInfos(Arrays.asList(first, second, explicit, blank));
        List<ExaminationFormFeeItemImportBO> fees = convert(source).getExaminationFormFeeItemImportBOList();
        assertEquals("小结A\n小结B", fees.get(0).getSummary());
        assertEquals("小结A", fees.get(1).getSummary());
        assertEquals("收费项明确小结", fees.get(2).getSummary());
        assertEquals("空白收费项的子项小结", fees.get(3).getSummary());
    }

    @Test
    public void allDepartmentTypesShouldDeriveFeeSummaryWithoutChangingSource() {
        for (String type : Arrays.asList("PACS", "LIS", "OTHER", "")) {
            DeptInfoRequest source = department("type-test", "普通科室", type);
            source.setSummary("科室额外内容");
            source.setFeeItemInfos(Collections.singletonList(fee("a", "收费项",
                    item("1", "原值", "小结第一行\r\n第二行"),
                    item("2", "另一个原值", "小结第一行\n第二行"), item("3", "3", null))));
            String original = JSON.toJSONString(source);
            ExaminationFormDepartImportBO result = convert(source);
            assertEquals("小结第一行\r\n第二行", result.getExaminationFormFeeItemImportBOList().get(0).getSummary());
            assertEquals("科室额外内容", result.getDepartmentSummary());
            assertEquals(original, JSON.toJSONString(source));
        }
    }

    @Test
    public void missingSummariesShouldStayEmptyAndNotUseDepartmentSummary() {
        DeptInfoRequest source = department("another-other", "普通查体科", "PACS");
        maintainedDepartment(source, "OTHER");
        source.setSummary("不属于具体收费项的科室小结");
        source.setFeeItemInfos(Collections.singletonList(fee("a", "收费项", item("1", "", "  "))));
        ExaminationFormFeeItemImportBO fee = convert(source).getExaminationFormFeeItemImportBOList().get(0);
        assertNull(fee.getSummary());
        assertEquals("", fee.getExaminationItemList().get(0).getExamItemValue());
    }

    @Test
    public void ordinarySourceOtherShouldDeriveFeeSummary() {
        DeptInfoRequest source = department("ordinary-source", "普通科室", "OTHER");
        source.setFeeItemInfos(Collections.singletonList(fee("a", "普通收费项", item("1", "6.0", "收费项小结"))));

        ExaminationFormDepartImportBO actual = convert(source);

        assertEquals("OTHER", actual.getDepartmentType());
        assertEquals("6.0", actual.getExaminationFormFeeItemImportBOList().get(0).getExaminationItemList().get(0).getExamItemValue());
        assertEquals("收费项小结", actual.getExaminationFormFeeItemImportBOList().get(0).getSummary());
    }

    @Test
    public void realPacsAndSameNameWithDifferentCodeShouldKeepOriginalContract() {
        for (DeptInfoRequest source : Arrays.asList(department("100", "超声科", "PACS"),
                department("930", "健康管理中心", "PACS"), department("929", "其他科室", "PACS"))) {
            source.setFeeItemInfos(Collections.singletonList(fee("a", "影像收费项", item("1", "影像所见", "影像结论"))));
            ExaminationFormDepartImportBO actual = convert(source);
            assertEquals("PACS", actual.getDepartmentType());
            ExaminationFormFeeItemImportBO fee = actual.getExaminationFormFeeItemImportBOList().get(0);
            assertEquals("影像结论", fee.getSummary());
            assertEquals("影像结论", fee.getExaminationItemList().get(0).getExamItemValue());
            assertEquals("影像所见", fee.getExaminationItemList().get(0).getItemImageDesc());
        }
    }

    @Test
    public void lisShouldKeepRawValueAndExplicitFeeSummary() {
        DeptInfoRequest source = department("200", "检验科", "LIS");
        FeeItemInfoRequest fee = fee("a", "检验收费项", item("1", "6.0", "不能替代数值的小结"));
        fee.setSummary("收费项小结");
        source.setFeeItemInfos(Collections.singletonList(fee));
        ExaminationFormDepartImportBO actual = convert(source);
        assertEquals("LIS", actual.getDepartmentType());
        assertEquals("6.0", actual.getExaminationFormFeeItemImportBOList().get(0).getExaminationItemList().get(0).getExamItemValue());
        assertEquals("收费项小结", actual.getExaminationFormFeeItemImportBOList().get(0).getSummary());
    }

    @Test
    public void arbitraryConfiguredOtherShouldPreserveSourceAndReadDictionaryOnly() {
        DeptInfoRequest source = department("arbitrary-code", "任意普通科室", "PACS");
        DictDepart maintained = maintainedDepartment(source, "OTHER");
        source.setFeeItemInfos(Collections.singletonList(fee("a", "查体收费项", item("1", "6.0", "收费项小结"))));
        String original = JSON.toJSONString(source);

        ExaminationFormDepartImportBO actual = convert(source);

        assertEquals("PACS", actual.getDepartmentType());
        ExaminationFormFeeItemImportBO actualFee = actual.getExaminationFormFeeItemImportBOList().get(0);
        assertEquals("6.0", actualFee.getExaminationItemList().get(0).getExamItemValue());
        assertEquals("收费项小结", actualFee.getSummary());
        assertEquals(original, JSON.toJSONString(source));
        assertEquals("OTHER", maintained.getDepartType());
        verify(departMapper).selectByDepartName("任意普通科室");
        verifyNoMoreInteractions(departMapper);
    }

    @Test
    public void maintainedPacsShouldNotReclassifySourceOtherOrLoseRawValue() {
        DeptInfoRequest source = department("image-code", "影像检查科", "OTHER");
        maintainedDepartment(source, "PACS");
        source.setFeeItemInfos(Collections.singletonList(fee("a", "影像收费项", item("1", "不能丢失的原值", null))));

        ExaminationFormDepartImportBO actual = convert(source);

        assertEquals("OTHER", actual.getDepartmentType());
        ExaminationFormFeeItemImportBO actualFee = actual.getExaminationFormFeeItemImportBOList().get(0);
        assertEquals("不能丢失的原值", actualFee.getExaminationItemList().get(0).getExamItemValue());
        assertNull(actualFee.getExaminationItemList().get(0).getItemImageDesc());
        assertNull(actualFee.getSummary());
        assertEquals("OTHER", source.getDepartType());
    }

    @Test
    public void healthCenterWithoutDictionaryShouldKeepSourcePacs() {
        DeptInfoRequest source = department("929", "健康管理中心", "PACS");
        source.setFeeItemInfos(Collections.singletonList(fee("a", "收费项", item("1", "原始所见", "原始结论"))));

        ExaminationFormDepartImportBO actual = convert(source);

        assertEquals("PACS", actual.getDepartmentType());
        assertEquals("原始结论", actual.getExaminationFormFeeItemImportBOList().get(0).getExaminationItemList().get(0).getExamItemValue());
        assertEquals("原始结论", actual.getExaminationFormFeeItemImportBOList().get(0).getSummary());
    }

    @Test
    public void blankOrUnsupportedMaintainedTypesShouldFallBackToSource() {
        for (String type : Arrays.asList(null, "", " ", "UNSUPPORTED")) {
            DeptInfoRequest source = department("929", "健康管理中心", "PACS");
            maintainedDepartment(source, type);
            source.setFeeItemInfos(Collections.singletonList(fee("a", "收费项", item("1", "原始所见", "原始结论"))));
            ExaminationFormDepartImportBO actual = convert(source);
            assertEquals("类型应沿用源PACS: " + type, "PACS", actual.getDepartmentType());
            assertEquals("原始结论", actual.getExaminationFormFeeItemImportBOList().get(0).getExaminationItemList().get(0).getExamItemValue());
        }
    }

    @Test
    public void maintainedLisShouldNotReclassifySourcePacsWhenDerivingFeeSummary() {
        DeptInfoRequest source = department("lab-code", "检验检查科", "PACS");
        maintainedDepartment(source, "LIS");
        source.setFeeItemInfos(Collections.singletonList(fee("a", "检验收费项", item("1", "6.0", "子项小结"))));

        ExaminationFormDepartImportBO actual = convert(source);

        assertEquals("PACS", actual.getDepartmentType());
        assertEquals("子项小结", actual.getExaminationFormFeeItemImportBOList().get(0).getExaminationItemList().get(0).getExamItemValue());
        assertEquals("6.0", actual.getExaminationFormFeeItemImportBOList().get(0).getExaminationItemList().get(0).getItemImageDesc());
        assertEquals("子项小结", actual.getExaminationFormFeeItemImportBOList().get(0).getSummary());
    }

    @Test
    public void savingNewNumericItemShouldUseRawNumberForDictionaryAndBusinessValue() {
        DictExamItem inserted = new DictExamItem();
        when(examMapper.selectByDeptAndFeeAndExam(1, 2, "1")).thenReturn(Collections.emptyList());
        when(examMapper.insertSelective(any(DictExamItem.class))).thenAnswer(call -> {
            DictExamItem item = call.getArgument(0);
            item.setIdExamItem(3);
            inserted.setValuetype(item.getValuetype());
            return 1;
        });
        VocaPatientExamItem persisted = persistSingleItem();
        assertEquals("2", inserted.getValuetype());
        assertEquals("6.0", persisted.getExamItemValue());
        assertEquals("完整小结", storedItemSummary(persisted));
        assertEquals("6.0", persisted.getDiagnosticResult());
        ArgumentCaptor<VocaPatientExamItemSign> sign = ArgumentCaptor.forClass(VocaPatientExamItemSign.class);
        verify(signMapper).insertSelective(sign.capture());
        assertEquals("6.0", sign.getValue().getSignValue());
    }

    @Test
    public void savingExistingItemShouldPreserveMaintainedDictionary() {
        DictExamItem existing = new DictExamItem();
        existing.setIdExamItem(3);
        existing.setExamItemName("1");
        existing.setValuetype("1");
        existing.setBasisTemplate("人工维护模板");
        when(examMapper.selectByDeptAndFeeAndExam(1, 2, "1")).thenReturn(Collections.singletonList(existing));
        assertEquals("6.0", persistSingleItem().getExamItemValue());
        assertEquals("1", existing.getValuetype());
        assertEquals("人工维护模板", existing.getBasisTemplate());
        verify(examMapper, never()).insertSelective(any(DictExamItem.class));
        verify(examMapper, never()).updateByPrimaryKeySelective(any(DictExamItem.class));
    }

    @Test
    public void savingPacsShouldPreserveDiagnosticResultSignAndAttachment() {
        DictExamItem existing = new DictExamItem();
        existing.setIdExamItem(3);
        existing.setExamItemName("1");
        when(examMapper.selectByDeptAndFeeAndExam(1, 2, "1")).thenReturn(Collections.singletonList(existing));
        DeptInfoRequest source = department("image-code", "影像检查科", "PACS");
        maintainedDepartment(source, "PACS");
        ExamItemInfoRequest sourceItem = item("1", "影像所见", "影像结论");
        ExamItemCheckUrl picture = new ExamItemCheckUrl();
        picture.setExamCheckFileUrl("https://example.invalid/image.png");
        sourceItem.setExamItemCheckUrls(Collections.singletonList(picture));
        source.setFeeItemInfos(Collections.singletonList(fee("2", "检查收费项", sourceItem)));

        VocaPatientExamItem persisted = persistSingleItem(source);

        assertEquals("影像结论", persisted.getExamItemValue());
        assertEquals("影像结论", storedItemSummary(persisted));
        assertEquals("影像所见", persisted.getDiagnosticResult());
        ArgumentCaptor<VocaPatientExamItemSign> sign = ArgumentCaptor.forClass(VocaPatientExamItemSign.class);
        verify(signMapper).insertSelective(sign.capture());
        assertEquals("影像所见", sign.getValue().getSignValue());
        ArgumentCaptor<VocaPatientExamItemPicture> storedPicture = ArgumentCaptor.forClass(VocaPatientExamItemPicture.class);
        verify(pictureMapper).insertSelective(storedPicture.capture());
        assertEquals(picture.getExamCheckFileUrl(), storedPicture.getValue().getPictureUrl());
    }

    @Test
    public void sourceOtherShouldKeepNullDiagnosticResultAndNotCreatePacsSign() {
        DictExamItem existing = new DictExamItem();
        existing.setIdExamItem(3);
        existing.setExamItemName("1");
        when(examMapper.selectByDeptAndFeeAndExam(1, 2, "1")).thenReturn(Collections.singletonList(existing));
        DeptInfoRequest source = department("ordinary-other", "普通查体科", "OTHER");
        maintainedDepartment(source, "OTHER");
        source.setFeeItemInfos(Collections.singletonList(fee("2", "检查收费项", item("1", "6.0", "收费项小结"))));

        VocaPatientExamItem persisted = persistSingleItem(source);

        assertEquals("6.0", persisted.getExamItemValue());
        assertEquals("收费项小结", storedItemSummary(persisted));
        assertNull(persisted.getDiagnosticResult());
        verify(signMapper, never()).insertSelective(any(VocaPatientExamItemSign.class));
    }

    @Test
    public void syncShouldSaveItemSummarySeparatelyForExistingAndNewItems() {
        for (boolean existing : new boolean[] {true, false}) {
            for (String summary : Arrays.asList("原始子项小结\r\n", "", null)) {
                setUp();
                DictExamItem dictionary = new DictExamItem();
                dictionary.setIdExamItem(3);
                dictionary.setExamItemName("1");
                when(examMapper.selectByDeptAndFeeAndExam(1, 2, "1")).thenReturn(Collections.singletonList(dictionary));
                DeptInfoRequest source = department("ordinary-code", "普通检查科", "PACS");
                maintainedDepartment(source, "OTHER");
                source.setFeeItemInfos(Collections.singletonList(fee("2", "检查收费项", item("1", "6.0", summary))));
                VocaPatientExamItem persisted = persistItem(source, true, existing);
                assertEquals("6.0", persisted.getExamItemValue());
                assertEquals(existing && summary == null ? "原有检查项小结" : summary, storedItemSummary(persisted));
            }
        }
    }

    private String storedItemSummary(VocaPatientExamItem item) {
        return JSON.parseObject(JSON.toJSONString(item)).getString("conclusion");
    }

    @Test
    public void syncShouldRefreshExistingFeeSummaryWithoutOverwritingOtherColumns() {
        EntityHelper.initEntityNameMap(DictFeeItem.class, new Config());
        EntityHelper.initEntityNameMap(VocaPatientFeeItem.class, new Config());
        DictFeeItemMapper dictionaryMapper = mock(DictFeeItemMapper.class);
        VocaPatientFeeItemMapper feeMapper = mock(VocaPatientFeeItemMapper.class);
        DictFeeItem dictionary = new DictFeeItem();
        dictionary.setIdFeeItem(2);
        when(dictionaryMapper.selectOneByExample(any())).thenReturn(dictionary);
        ReflectionTestUtils.setField(service, "dictFeeItemMapper", dictionaryMapper);
        ReflectionTestUtils.setField(service, "vocaPatientFeeItemMapper", feeMapper);
        for (String summary : Arrays.asList("归集后的小结", "", null, "已有小结")) {
            clearInvocations(feeMapper);
            VocaPatientFeeItem existing = new VocaPatientFeeItem();
            existing.setIdPatientFeeItem(4);
            existing.setSummary("已有小结");
            existing.setExamineName("原医生");
            when(feeMapper.selectOneByExample(any())).thenReturn(existing);
            ExaminationFormFeeItemImportBO incoming = new ExaminationFormFeeItemImportBO();
            incoming.setFeeItemName("检查收费项");
            incoming.setSummary(summary);
            ExaminationFormDepartImportBO department = new ExaminationFormDepartImportBO();
            ReflectionTestUtils.invokeMethod(service, "updateFeeItem", 10, 1,
                    Collections.singletonList(incoming), department);
            if (summary == null || "已有小结".equals(summary)) {
                verify(feeMapper, never()).updateByPrimaryKeySelective(any(VocaPatientFeeItem.class));
            } else {
                ArgumentCaptor<VocaPatientFeeItem> saved = ArgumentCaptor.forClass(VocaPatientFeeItem.class);
                verify(feeMapper).updateByPrimaryKeySelective(saved.capture());
                assertEquals(Integer.valueOf(4), saved.getValue().getIdPatientFeeItem());
                assertEquals(summary, saved.getValue().getSummary());
                assertNull(saved.getValue().getExamineName());
            }
        }
    }

    private VocaPatientExamItem persistSingleItem() {
        DeptInfoRequest source = department("ordinary-other", "普通检查科", "PACS");
        maintainedDepartment(source, "OTHER");
        source.setFeeItemInfos(Collections.singletonList(fee("2", "检查收费项", item("1", "6.0", "完整小结"))));
        return persistSingleItem(source);
    }

    private VocaPatientExamItem persistSingleItem(DeptInfoRequest source) {
        return persistItem(source, false, true);
    }

    private VocaPatientExamItem persistItem(DeptInfoRequest source, boolean synchronize, boolean existing) {
        EntityHelper.initEntityNameMap(com.hjk.init.hems.hemsinterface.domain.tr.DictFeeExam.class, new Config());
        EntityHelper.initEntityNameMap(VocaPatientFeeItem.class, new Config());
        EntityHelper.initEntityNameMap(VocaPatientExamItem.class, new Config());
        EntityHelper.initEntityNameMap(VocaPatientExamItemSign.class, new Config());
        DictFeeExamMapper feeExamMapper = mock(DictFeeExamMapper.class);
        when(feeExamMapper.insertSelective(any())).thenReturn(1);
        VocaPatientFeeItemMapper feeMapper = mock(VocaPatientFeeItemMapper.class);
        VocaPatientFeeItem fee = new VocaPatientFeeItem();
        fee.setIdPatientFeeItem(4);
        when(feeMapper.selectByExample(any())).thenReturn(Collections.singletonList(fee));
        VocaPatientExamItemMapper patientExamMapper = mock(VocaPatientExamItemMapper.class);
        when(patientExamMapper.insertSelective(any())).thenAnswer(call -> {
            ((VocaPatientExamItem) call.getArgument(0)).setIdPatientExamItem(5);
            return 1;
        });
        when(patientExamMapper.updateByPrimaryKey(any())).thenReturn(1);
        VocaPatientExamItem saved = JSON.parseObject("{\"conclusion\":\"原有检查项小结\"}", VocaPatientExamItem.class);
        saved.setIdPatientExamItem(5);
        when(patientExamMapper.selectByExample(any())).thenReturn(existing ? Collections.singletonList(saved) : Collections.emptyList());
        ReflectionTestUtils.setField(service, "dictFeeExamMapper", feeExamMapper);
        ReflectionTestUtils.setField(service, "vocaPatientFeeItemMapper", feeMapper);
        ReflectionTestUtils.setField(service, "vocaPatientExamItemMapper", patientExamMapper);
        ExaminationFormDepartImportBO depart = convert(source);
        assertNotNull(depart);
        assertNotNull(depart.getExaminationFormFeeItemImportBOList());
        assertEquals(1, depart.getExaminationFormFeeItemImportBOList().size());
        assertNotNull(depart.getExaminationFormFeeItemImportBOList().get(0).getExaminationItemList());
        DictFeeItem dictionary = new DictFeeItem();
        dictionary.setIdDepart(1);
        dictionary.setIdFeeItem(2);
        dictionary.setFeeItemName("检查收费项");
        ArgumentCaptor<VocaPatientExamItem> captor = ArgumentCaptor.forClass(VocaPatientExamItem.class);
        List<ExaminationFormItemImportBO> items = depart.getExaminationFormFeeItemImportBOList().get(0).getExaminationItemList();
        if (synchronize) {
            ReflectionTestUtils.invokeMethod(service, "updateExamItem", 10, dictionary, items, depart, fee);
        } else {
            service.saveExamItem(10, dictionary, items, depart);
        }
        if (synchronize && existing) {
            verify(patientExamMapper).updateByPrimaryKey(captor.capture());
        } else {
            verify(patientExamMapper).insertSelective(captor.capture());
        }
        return captor.getValue();
    }

    private DictDepart maintainedDepartment(DeptInfoRequest source, String type) {
        DictDepart result = new DictDepart();
        result.setIdDepart(1);
        result.setDepartName(source.getDeptName());
        result.setDepartType(type);
        when(departMapper.selectByDepartName(source.getDeptName())).thenReturn(result);
        return result;
    }

    private ExaminationFormDepartImportBO convert(DeptInfoRequest source) {
        PatientInfoRequest patient = new PatientInfoRequest();
        patient.setPatientName("接入测试");
        patient.setPatientCode("TEST_HEALTH_CENTER");
        patient.setAge("27");
        patient.setGender("女");
        patient.setDeptInfos(Collections.singletonList(source));
        ExaminationFormImportBO result = new ExaminationFormImportBO();
        service.setPatientInfo(patient, result);
        return result.getHospitalDepartmentList().get(0);
    }

    private DeptInfoRequest sourceDepartment() throws Exception {
        try (InputStream stream = getClass().getResourceAsStream("/zhenlang/health-center-source.json")) {
            assertNotNull(stream);
            String text = new Scanner(stream, StandardCharsets.UTF_8.name()).useDelimiter("\\A").next();
            return JSON.parseObject(text, DeptInfoRequest.class);
        }
    }

    private DeptInfoRequest department(String code, String name, String type) {
        DeptInfoRequest result = new DeptInfoRequest();
        result.setDeptId(code);
        result.setDeptName(name);
        result.setDepartType(type);
        return result;
    }

    private FeeItemInfoRequest fee(String code, String name, ExamItemInfoRequest... items) {
        FeeItemInfoRequest result = new FeeItemInfoRequest();
        result.setFeeItemId(code);
        result.setFeeItemName(name);
        result.setExamItemInfos(Arrays.asList(items));
        return result;
    }

    private ExamItemInfoRequest item(String code, String value, String summary) {
        ExamItemInfoRequest result = new ExamItemInfoRequest();
        result.setExamItemId(code);
        result.setExamItemName(code);
        result.setExamItemValue(value);
        result.setExamItemSummary(summary);
        return result;
    }
}
