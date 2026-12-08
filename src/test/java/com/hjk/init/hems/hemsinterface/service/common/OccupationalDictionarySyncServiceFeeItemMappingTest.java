package com.hjk.init.hems.hemsinterface.service.common;

import com.hjk.init.hems.hemsinterface.config.OccupationalSyncSwitch;
import com.hjk.init.hems.hemsinterface.domain.dto.occupational.TargetFeeItemRef;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewFeeItemDict;
import com.hjk.init.hems.hemsinterface.domain.tr.DictFeeItem;
import com.hjk.init.hems.hemsinterface.domain.tr.OcdDictFactorStatusFeeItem;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictFeeItemMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.OccupationalDictMapper;
import com.hjk.init.hems.hemsinterface.mapper.wj.common.SyncExamDataMapper;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 收费项映射逻辑单元测试（F08-I01）。
 *
 * <p>覆盖：InterfaceCode1 稳定关联优先、按名称匹配并回填、同名多条取最小 ID、主检缺则新建、
 * 体软字典缺该收费项时判为无法映射、体软收费项字典读取为空时放弃映射（返回 null）。</p>
 *
 * @author zlp
 * @since 2026-09-22
 */
@RunWith(MockitoJUnitRunner.class)
public class OccupationalDictionarySyncServiceFeeItemMappingTest {

    @Mock
    private OccupationalSyncSwitch occupationalSyncSwitch;
    @Mock
    private SyncExamDataMapper syncExamDataMapper;
    @Mock
    private OccupationalDictMapper occupationalDictMapper;
    @Mock
    private DictFeeItemMapper dictFeeItemMapper;

    @InjectMocks
    private OccupationalDictionarySyncService service;

    @Before
    public void setUp() {
        when(occupationalDictMapper.selectDepartmentNameIdPairs()).thenReturn(new ArrayList<>());
    }

    @Test
    public void InterfaceCode1已建立稳定关联时直接命中且不按名称匹配() {
        givenSourceFeeItems(feeItemDict(101, "噪声检测", null));
        givenTargetFeeItems(targetFeeItem(9001, "完全不同的名字", "101"));

        Map<Integer, Integer> mapping = buildMapping(Arrays.asList(relation(1, 101)));

        assertEquals(Integer.valueOf(9001), mapping.get(101));
        // 已稳定关联，不应再有回填动作
        verify(occupationalDictMapper, never()).updateFeeItemInterfaceCode(anyInt(), anyString());
    }

    @Test
    public void 按名称命中且两侧名称唯一时回填InterfaceCode1() {
        givenSourceFeeItems(feeItemDict(102, "纯音测听", null));
        givenTargetFeeItems(targetFeeItem(9002, "纯音测听", null));

        Map<Integer, Integer> mapping = buildMapping(Arrays.asList(relation(2, 102)));

        assertEquals(Integer.valueOf(9002), mapping.get(102));
        verify(occupationalDictMapper, times(1)).updateFeeItemInterfaceCode(9002, "102");
    }

    @Test
    public void 主检同名多条时取ID最小的收费项且不回填() {
        givenSourceFeeItems(feeItemDict(103, "血常规", null));
        givenTargetFeeItems(targetFeeItem(9009, "血常规", null), targetFeeItem(9003, "血常规", null));

        Map<Integer, Integer> mapping = buildMapping(Arrays.asList(relation(3, 103)));

        assertEquals(Integer.valueOf(9003), mapping.get(103));
        verify(occupationalDictMapper, never()).updateFeeItemInterfaceCode(anyInt(), anyString());
    }

    @Test
    public void 主检不存在同名收费项时新建并记录InterfaceCode1() {
        givenSourceFeeItems(feeItemDict(104, "肺通气功能检查", null));
        givenTargetFeeItems();
        when(dictFeeItemMapper.insertSelective(any(DictFeeItem.class))).thenReturn(1);
        when(occupationalDictMapper.selectFeeItemIdByName("肺通气功能检查")).thenReturn(9004);

        Map<Integer, Integer> mapping = buildMapping(Arrays.asList(relation(4, 104)));

        assertEquals(Integer.valueOf(9004), mapping.get(104));
        verify(dictFeeItemMapper, times(1)).insertSelective(any(DictFeeItem.class));
    }

    @Test
    public void 体软字典里查不到该收费项时判为无法映射() {
        // 体软字典非空（否则按源库读取异常处理），但缺少关系行引用的那个收费项
        givenSourceFeeItems(feeItemDict(999, "其它收费项", null));
        givenTargetFeeItems();

        Object result = invokeBuildMapping(Arrays.asList(relation(5, 105)));

        Map<Integer, Integer> mapping = mappingOf(result);
        assertTrue("不应产生映射", mapping.isEmpty());
        assertEquals("应记录 1 个无法映射的收费项", 1, unresolvedOf(result).size());
        assertEquals(Integer.valueOf(105), unresolvedOf(result).get(0));
        verify(dictFeeItemMapper, never()).insertSelective(any(DictFeeItem.class));
    }

    @Test
    public void 体软收费项字典读取为空时放弃映射返回null() {
        when(syncExamDataMapper.queryFeeItemDictList()).thenReturn(new ArrayList<>());

        Object result = invokeBuildMapping(Arrays.asList(relation(6, 106)));

        assertEquals("源库读取异常时必须返回 null（调用方据此不写不清理）", null, result);
        verify(occupationalDictMapper, never()).updateFeeItemInterfaceCode(anyInt(), anyString());
        verify(dictFeeItemMapper, never()).insertSelective(any(DictFeeItem.class));
    }

    /* ============================ 构造与反射辅助 ============================ */

    @SuppressWarnings("unchecked")
    private Map<Integer, Integer> buildMapping(List<OcdDictFactorStatusFeeItem> relations) {
        return (Map<Integer, Integer>) ReflectionTestUtils.getField(invokeBuildMapping(relations), "sourceToTarget");
    }

    private Object invokeBuildMapping(List<OcdDictFactorStatusFeeItem> relations) {
        return ReflectionTestUtils.invokeMethod(service, "buildFeeItemMapping", relations);
    }

    @SuppressWarnings("unchecked")
    private Map<Integer, Integer> mappingOf(Object mappingResult) {
        return (Map<Integer, Integer>) ReflectionTestUtils.getField(mappingResult, "sourceToTarget");
    }

    @SuppressWarnings("unchecked")
    private List<Integer> unresolvedOf(Object mappingResult) {
        return (List<Integer>) ReflectionTestUtils.getField(mappingResult, "unresolvedSourceIds");
    }

    private void givenSourceFeeItems(ReportViewFeeItemDict... items) {
        when(syncExamDataMapper.queryFeeItemDictList()).thenReturn(new ArrayList<>(Arrays.asList(items)));
    }

    private void givenTargetFeeItems(TargetFeeItemRef... items) {
        when(occupationalDictMapper.selectFeeItemRefs()).thenReturn(new ArrayList<>(Arrays.asList(items)));
    }

    private ReportViewFeeItemDict feeItemDict(Integer id, String name, String departName) {
        ReportViewFeeItemDict dict = new ReportViewFeeItemDict();
        dict.setIdFeeItem(id);
        dict.setFeeItemName(name);
        dict.setDepartName(departName);
        return dict;
    }

    private TargetFeeItemRef targetFeeItem(Integer id, String name, String interfaceCode1) {
        TargetFeeItemRef ref = new TargetFeeItemRef();
        ref.setIdFeeItem(id);
        ref.setFeeItemName(name);
        ref.setInterfaceCode1(interfaceCode1);
        return ref;
    }

    private OcdDictFactorStatusFeeItem relation(Integer pk, Integer sourceFeeItemId) {
        OcdDictFactorStatusFeeItem item = new OcdDictFactorStatusFeeItem();
        item.setFactorStatusFeeItemId(pk);
        item.setFactorStatusId(1);
        item.setIdFeeItem(sourceFeeItemId);
        return item;
    }
}
