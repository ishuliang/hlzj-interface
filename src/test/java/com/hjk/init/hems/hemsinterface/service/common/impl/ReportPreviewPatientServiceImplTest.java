package com.hjk.init.hems.hemsinterface.service.common.impl;

import com.hjk.init.hems.hemsinterface.exceptions.MyBusinessException;
import com.hjk.init.hems.hemsinterface.mapper.wj.WjVocapatientMapper;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static org.mockito.Mockito.when;

/**
 * 覆盖 ReportPreviewPatientServiceImpl 的四个分支：入参为空、查无记录、映射不唯一、正常返回。
 * 正常返回断言返回体为 String，避免后续调整返回码/异常类型时无意破坏与 hlzj 的契约。
 */
@RunWith(MockitoJUnitRunner.class)
public class ReportPreviewPatientServiceImplTest {

    private ReportPreviewPatientServiceImpl reportPreviewPatientService;

    @Mock
    private WjVocapatientMapper wjVocapatientMapper;

    @Before
    public void setUp() {
        reportPreviewPatientService = new ReportPreviewPatientServiceImpl();
        ReflectionTestUtils.setField(reportPreviewPatientService, "wjVocapatientMapper", wjVocapatientMapper);
    }

    @Test
    public void shouldRejectBlankPatientCode() {
        try {
            reportPreviewPatientService.findThirdPatientId("   ");
            fail("空白体检号应当抛出业务异常");
        } catch (MyBusinessException e) {
            assertEquals("patientCode不能为空", e.getMsg());
        }
    }

    @Test
    public void shouldRejectWhenNoMappingFound() {
        when(wjVocapatientMapper.selectIdPatientsByPatientCode("P001"))
                .thenReturn(Collections.<Integer>emptyList());

        try {
            reportPreviewPatientService.findThirdPatientId("P001");
            fail("查无映射应当抛出业务异常");
        } catch (MyBusinessException e) {
            assertTrue(e.getMsg().contains("未查询到报告预览患者映射"));
        }
    }

    @Test
    public void shouldRejectWhenMappingNotUnique() {
        when(wjVocapatientMapper.selectIdPatientsByPatientCode("P001")).thenReturn(Arrays.asList(11, 22));

        try {
            reportPreviewPatientService.findThirdPatientId("P001");
            fail("映射不唯一应当抛出业务异常");
        } catch (MyBusinessException e) {
            assertTrue(e.getMsg().contains("报告预览患者映射不唯一"));
        }
    }

    @Test
    public void shouldReturnThirdPatientIdWhenMappingUnique() {
        when(wjVocapatientMapper.selectIdPatientsByPatientCode("P001"))
                .thenReturn(Collections.singletonList(42));

        assertEquals("42", reportPreviewPatientService.findThirdPatientId("P001"));
    }
}
