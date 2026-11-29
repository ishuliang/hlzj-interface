package com.hjk.init.hems.hemsinterface.service.common.impl;

import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientDangerValue;
import com.hjk.init.hems.hemsinterface.domain.wj.WjViewDangerValueCommon;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocaPatientDangerValueMapper;
import com.hjk.init.hems.hemsinterface.mapper.wj.common.WjViewDangerValueMapper;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.test.util.ReflectionTestUtils;
import tk.mybatis.mapper.entity.Config;
import tk.mybatis.mapper.mapperhelper.EntityHelper;

import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 防回归（Redmine #21859）：视图 V_ZNZJ_AbnormalResult 的 AbnormalType 必须原样落到
 * VocaPatientDangerValue.abnormalType，且新数据不再写 dangerValue 业务标记。
 * 同时是“不要做值归一”的守卫：B类/A类 原样传递，归一由 hlzj 侧负责。
 */
@RunWith(MockitoJUnitRunner.class)
public class CommonDangerValueServiceImplTest {

    @Mock
    private VocaPatientDangerValueMapper vocaPatientDangerValueMapper;

    @Mock
    private WjViewDangerValueMapper wjViewDangerValueMapper;

    private CommonDangerValueServiceImpl service;

    @Before
    public void setUp() {
        // tk.mybatis 的 new Example(实体类) 依赖实体表名映射，脱离 Spring 容器时需手动注册
        EntityHelper.initEntityNameMap(WjViewDangerValueCommon.class, new Config());
        service = new CommonDangerValueServiceImpl();
        ReflectionTestUtils.setField(service, "vocaPatientDangerValueMapper", vocaPatientDangerValueMapper);
        ReflectionTestUtils.setField(service, "wjViewDangerValueMapper", wjViewDangerValueMapper);
    }

    @Test
    public void shouldPersistAbnormalTypeVerbatimAndStopWritingDangerValue() {
        when(wjViewDangerValueMapper.selectByExample(any()))
                .thenReturn(Collections.singletonList(viewRecord("胸椎侧弯", "B类")));
        when(vocaPatientDangerValueMapper.batchInsert(anyList())).thenReturn(1);

        assertTrue(service.getAndSaveDangerValue(1001, "1260915080"));

        ArgumentCaptor<List> captor = ArgumentCaptor.forClass(List.class);
        verify(vocaPatientDangerValueMapper).batchInsert(captor.capture());
        VocaPatientDangerValue saved = (VocaPatientDangerValue) captor.getValue().get(0);

        assertEquals("B类", saved.getAbnormalType());
        assertNull("dangerValue 列只做数据库兼容，不再承载业务标记", saved.getDangerValue());
        assertEquals(Integer.valueOf(1001), saved.getIdPatient());
        assertEquals("CT室", saved.getDepartName());
        assertEquals("胸椎正侧位", saved.getExamItemName());
        assertEquals("胸椎侧弯", saved.getDangerDescription());
    }

    @Test
    public void shouldKeepARecordAbnormalTypeUnnormalized() {
        when(wjViewDangerValueMapper.selectByExample(any()))
                .thenReturn(Collections.singletonList(viewRecord("肺结节", "A类")));
        when(vocaPatientDangerValueMapper.batchInsert(anyList())).thenReturn(1);

        assertTrue(service.getAndSaveDangerValue(1002, "1260915081"));

        ArgumentCaptor<List> captor = ArgumentCaptor.forClass(List.class);
        verify(vocaPatientDangerValueMapper).batchInsert(captor.capture());
        VocaPatientDangerValue saved = (VocaPatientDangerValue) captor.getValue().get(0);

        assertEquals("A类", saved.getAbnormalType());
        assertNull(saved.getDangerValue());
    }

    @Test
    public void shouldKeepNullAbnormalTypeAsNull() {
        when(wjViewDangerValueMapper.selectByExample(any()))
                .thenReturn(Collections.singletonList(viewRecord("历史脏数据", null)));
        when(vocaPatientDangerValueMapper.batchInsert(anyList())).thenReturn(1);

        assertTrue(service.getAndSaveDangerValue(1003, "1260915082"));

        ArgumentCaptor<List> captor = ArgumentCaptor.forClass(List.class);
        verify(vocaPatientDangerValueMapper).batchInsert(captor.capture());
        VocaPatientDangerValue saved = (VocaPatientDangerValue) captor.getValue().get(0);

        assertNull(saved.getAbnormalType());
        assertNull(saved.getDangerValue());
    }

    @Test
    public void shouldNotInsertWhenViewReturnsNothing() {
        when(wjViewDangerValueMapper.selectByExample(any())).thenReturn(Collections.<WjViewDangerValueCommon>emptyList());

        assertTrue(service.getAndSaveDangerValue(1004, "1260915083"));

        verify(vocaPatientDangerValueMapper, never()).batchInsert(anyList());
    }

    private WjViewDangerValueCommon viewRecord(String dangerDescription, String abnormalType) {
        WjViewDangerValueCommon view = new WjViewDangerValueCommon();
        view.setPatientCode("1260915080");
        view.setDepartName("CT室");
        view.setExamItemName("胸椎正侧位");
        view.setDangerDescription(dangerDescription);
        view.setAbnormalType(abnormalType);
        return view;
    }
}
