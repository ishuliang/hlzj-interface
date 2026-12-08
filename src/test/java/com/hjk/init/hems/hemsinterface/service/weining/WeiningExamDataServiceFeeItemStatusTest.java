package com.hjk.init.hems.hemsinterface.service.weining;

import com.hjk.init.hems.hemsinterface.domain.bo.ExaminationFormDepartImportBO;
import com.hjk.init.hems.hemsinterface.domain.bo.ExaminationFormFeeItemImportBO;
import com.hjk.init.hems.hemsinterface.domain.tr.DictFeeItem;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientFeeItem;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictFeeItemMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocaPatientFeeItemMapper;
import com.hjk.init.hems.hemsinterface.service.weining.impl.ExamDataServiceImpl;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.test.util.ReflectionTestUtils;
import tk.mybatis.mapper.entity.Config;
import tk.mybatis.mapper.entity.Example;
import tk.mybatis.mapper.mapperhelper.EntityHelper;

import java.math.BigDecimal;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class WeiningExamDataServiceFeeItemStatusTest {

    @Mock
    private DictFeeItemMapper dictFeeItemMapper;

    @Mock
    private VocaPatientFeeItemMapper vocaPatientFeeItemMapper;

    private ExamDataServiceImpl service;

    @Before
    public void setUp() {
        Config config = new Config();
        EntityHelper.initEntityNameMap(DictFeeItem.class, config);
        EntityHelper.initEntityNameMap(VocaPatientFeeItem.class, config);
        service = new ExamDataServiceImpl();
        ReflectionTestUtils.setField(service, "dictFeeItemMapper", dictFeeItemMapper);
        ReflectionTestUtils.setField(service, "vocaPatientFeeItemMapper", vocaPatientFeeItemMapper);
        ReflectionTestUtils.setField(service, "springHospital", "renji");
        when(dictFeeItemMapper.selectOneByExample(any(Example.class))).thenReturn(dictFeeItem());
        when(vocaPatientFeeItemMapper.updateByPrimaryKeySelective(any(VocaPatientFeeItem.class))).thenReturn(1);
    }

    @Test
    public void importReportShouldPersistDeclinedAndForceEndToExistingFeeItem() {
        VocaPatientFeeItem existing = existingFeeItem("1", "原备注");
        when(vocaPatientFeeItemMapper.selectByExample(any(Example.class)))
                .thenReturn(Collections.singletonList(existing));

        service.saveFeeItem(10, 1,
                Collections.singletonList(feeItem(true, true)), deptInfo());

        ArgumentCaptor<VocaPatientFeeItem> captor = ArgumentCaptor.forClass(VocaPatientFeeItem.class);
        verify(vocaPatientFeeItemMapper).updateByPrimaryKeySelective(captor.capture());
        VocaPatientFeeItem updated = captor.getValue();
        assertEquals(Integer.valueOf(7), updated.getIdPatientFeeItem());
        assertEquals("3", updated.getIsExamine());
        assertEquals("50007", updated.getThirdFeeCode());
        assertEquals("原备注;[WEINING_FORCE_END]", updated.getNote());
    }

    @Test
    public void importReportShouldRestoreDeclinedFalseAndRemoveForceEndMarker() {
        VocaPatientFeeItem existing = existingFeeItem("3", "原备注;[WEINING_FORCE_END]");
        when(vocaPatientFeeItemMapper.selectByExample(any(Example.class)))
                .thenReturn(Collections.singletonList(existing));

        service.saveFeeItem(10, 1,
                Collections.singletonList(feeItem(false, false)), deptInfo());

        ArgumentCaptor<VocaPatientFeeItem> captor = ArgumentCaptor.forClass(VocaPatientFeeItem.class);
        verify(vocaPatientFeeItemMapper).updateByPrimaryKeySelective(captor.capture());
        VocaPatientFeeItem updated = captor.getValue();
        assertEquals("1", updated.getIsExamine());
        assertEquals("50007", updated.getThirdFeeCode());
        assertEquals("原备注", updated.getNote());
    }

    @Test
    public void importReportShouldInsertFeeItemAndPersistStatusWhenLocalFeeItemNotExists() {
        when(vocaPatientFeeItemMapper.selectByExample(any(Example.class)))
                .thenReturn(Collections.emptyList());
        when(vocaPatientFeeItemMapper.insertSelective(any(VocaPatientFeeItem.class))).thenReturn(1);

        service.saveFeeItem(10, 1,
                Collections.singletonList(feeItem(true, true)), deptInfo());

        ArgumentCaptor<VocaPatientFeeItem> captor = ArgumentCaptor.forClass(VocaPatientFeeItem.class);
        verify(vocaPatientFeeItemMapper).insertSelective(captor.capture());
        VocaPatientFeeItem inserted = captor.getValue();
        assertEquals("3", inserted.getIsExamine());
        assertEquals("50007", inserted.getThirdFeeCode());
        assertEquals("[WEINING_FORCE_END]", inserted.getNote());
    }

    private ExaminationFormFeeItemImportBO feeItem(Boolean declined, Boolean forceEnd) {
        ExaminationFormFeeItemImportBO request = new ExaminationFormFeeItemImportBO();
        request.setFeeItemCode("50007");
        request.setFeeItemName("脑健康检测");
        request.setIsState("1");
        request.setDeclined(declined);
        request.setForceEnd(forceEnd);
        return request;
    }

    private ExaminationFormDepartImportBO deptInfo() {
        ExaminationFormDepartImportBO request = new ExaminationFormDepartImportBO();
        request.setDepartmentName("健康管理中心");
        return request;
    }

    private DictFeeItem dictFeeItem() {
        DictFeeItem item = new DictFeeItem();
        item.setIdFeeItem(2);
        item.setIdDepart(1);
        item.setFeeItemName("脑健康检测");
        item.setPrice(BigDecimal.ONE);
        return item;
    }

    private VocaPatientFeeItem existingFeeItem(String isExamine, String note) {
        VocaPatientFeeItem item = new VocaPatientFeeItem();
        item.setIdPatientFeeItem(7);
        item.setIdPatient(10);
        item.setIdFeeItem(2);
        item.setFeeItemName("脑健康检测");
        item.setIsExamine(isExamine);
        item.setNote(note);
        item.setThirdFeeCode("50007");
        return item;
    }
}
