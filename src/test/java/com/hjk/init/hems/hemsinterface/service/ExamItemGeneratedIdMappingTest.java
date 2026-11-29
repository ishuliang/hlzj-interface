package com.hjk.init.hems.hemsinterface.service;

import com.hjk.init.hems.hemsinterface.domain.tr.*;
import com.hjk.init.hems.hemsinterface.exceptions.MyBusinessException;
import com.hjk.init.hems.hemsinterface.mapper.tr.*;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.BeanWrapperImpl;
import tk.mybatis.mapper.entity.Config;
import tk.mybatis.mapper.entity.Example;
import tk.mybatis.mapper.mapperhelper.EntityHelper;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 以各接口真实入口验证：同名旧项不能抢走新建字典项的收费映射和患者明细。
 */
@RunWith(Parameterized.class)
public class ExamItemGeneratedIdMappingTest {
    private static final int OLD_ID = 67;
    private static final int NEW_ID = 675;
    private static final String ITEM_NAME = "淋巴细胞绝对值";

    @Parameterized.Parameters(name = "{0}.{1}")
    public static Collection<Object[]> entries() {
        List<Object[]> entries = new ArrayList<>();
        for (String hospital : Arrays.asList("zhenlang", "tiaoding", "weining", "zhongke", "tianrui")) {
            entries.add(new Object[]{hospital, "saveExamItem"});
            entries.add(new Object[]{hospital, "updateExamItem"});
        }
        entries.add(new Object[]{"tianrui", "saveExamItemInfo"});
        return entries;
    }

    private final String hospital;
    private final String entry;
    private Object service;
    private Method method;
    private Object request;
    private Object department;
    private DictExamItemMapper examMapper;
    private DictFeeExamMapper relationMapper;
    private VocaPatientExamItemMapper patientExamMapper;
    private VocaPatientFeeItem patientFee;
    private DictFeeItem fee;
    private int insertCount;
    private boolean returnGeneratedId;
    private DictExamItem inserted;
    private DictExamItem old;

    public ExamItemGeneratedIdMappingTest(String hospital, String entry) {
        this.hospital = hospital;
        this.entry = entry;
    }

    @Before
    public void setUp() throws Exception {
        initEntities();
        Class<?> type = Class.forName("com.hjk.init.hems.hemsinterface.service."
                + hospital + ".impl.ExamDataServiceImpl");
        service = type.newInstance();
        injectDependencies(type);
        method = Arrays.stream(type.getDeclaredMethods())
                .filter(candidate -> candidate.getName().equals(entry)).findFirst().get();
        method.setAccessible(true);
        setupRequests();
        setupMappers();
    }

    private void initEntities() {
        Config config = new Config();
        for (Class<?> type : Arrays.asList(DictExamItem.class, DictFeeExam.class, DictFeeItem.class,
                VocaPatientFeeItem.class, VocaPatientExamItem.class, VocaPatientExamItemSign.class)) {
            EntityHelper.initEntityNameMap(type, config);
        }
    }

    private void injectDependencies(Class<?> type) throws IllegalAccessException {
        for (Field field : type.getDeclaredFields()) {
            if (field.getType().getName().contains(".mapper.") || field.getType() == SysConfigService.class) {
                field.setAccessible(true);
                Object dependency = mock(field.getType());
                field.set(service, dependency);
                if (dependency instanceof DictExamItemMapper) examMapper = (DictExamItemMapper) dependency;
                if (dependency instanceof DictFeeExamMapper) relationMapper = (DictFeeExamMapper) dependency;
                if (dependency instanceof VocaPatientExamItemMapper) patientExamMapper = (VocaPatientExamItemMapper) dependency;
            }
        }
    }

    private void setupRequests() throws Exception {
        ParameterizedType itemsType = (ParameterizedType) method.getGenericParameterTypes()[2];
        request = ((Class<?>) itemsType.getActualTypeArguments()[0]).newInstance();
        BeanWrapperImpl item = new BeanWrapperImpl(request);
        item.setPropertyValue(item.isWritableProperty("itemName") ? "itemName" : "examItemName", ITEM_NAME);
        item.setPropertyValue("examItemValue", "2.1");
        if (item.isWritableProperty("itemCheckResult")) item.setPropertyValue("itemCheckResult", "2.1");
        if (item.isWritableProperty("examItemId")) item.setPropertyValue("examItemId", "L001");
        department = method.getParameterTypes()[3].newInstance();
        BeanWrapperImpl dept = new BeanWrapperImpl(department);
        dept.setPropertyValue(dept.isWritableProperty("departmentType") ? "departmentType" : "departType", "LIS");
        fee = new DictFeeItem();
        fee.setIdFeeItem(398);
        fee.setIdDepart(2);
        fee.setFeeItemName("网织红细胞(含血常规)");
        patientFee = new VocaPatientFeeItem();
        patientFee.setIdPatientFeeItem(700);
        patientFee.setIdPatient(100);
        patientFee.setIdFeeItem(398);
        patientFee.setFeeItemName(fee.getFeeItemName());
        old = new DictExamItem();
        old.setIdExamItem(OLD_ID);
        old.setIdDepart(2);
        old.setExamItemName(ITEM_NAME);
    }

    private void setupMappers() throws Exception {
        insertCount = 1;
        returnGeneratedId = true;
        // 首次三元组查询不命中，但不带收费项的宽查询会把同名旧项放在第一条。
        when(examMapper.selectByDeptAndFeeAndExam(2, 398, ITEM_NAME)).thenReturn(Collections.emptyList());
        if ("tianrui".equals(hospital)) {
            when(examMapper.selectByExample(any(Example.class)))
                    .thenReturn(Collections.emptyList(), Collections.singletonList(old));
        } else {
            when(examMapper.selectByExample(any(Example.class))).thenReturn(Collections.singletonList(old));
        }
        when(examMapper.insertSelective(any(DictExamItem.class))).thenAnswer(call -> {
            inserted = call.getArgument(0);
            if (returnGeneratedId) inserted.setIdExamItem(NEW_ID);
            return insertCount;
        });
        when(relationMapper.insertSelective(any(DictFeeExam.class))).thenReturn(1);
        when(patientExamMapper.insertSelective(any(VocaPatientExamItem.class))).thenAnswer(call -> {
            ((VocaPatientExamItem) call.getArgument(0)).setIdPatientExamItem(800);
            return 1;
        });
        Field patientFeeField = Arrays.stream(service.getClass().getDeclaredFields())
                .filter(field -> field.getType() == VocaPatientFeeItemMapper.class).findFirst().get();
        patientFeeField.setAccessible(true);
        VocaPatientFeeItemMapper mapper = (VocaPatientFeeItemMapper) patientFeeField.get(service);
        when(mapper.selectByExample(any(Example.class))).thenReturn(Collections.singletonList(patientFee));
    }

    @Test
    public void newItemMustOwnBothFeeRelationAndPatientResult() {
        invokeEntry();
        assertPersistedIds(NEW_ID);
        verify(examMapper, times(1)).insertSelective(any(DictExamItem.class));
    }

    @Test
    public void existingItemMustRemainReusable() {
        when(examMapper.selectByDeptAndFeeAndExam(2, 398, ITEM_NAME)).thenReturn(Collections.singletonList(old));
        when(examMapper.selectByExample(any(Example.class))).thenReturn(Collections.singletonList(old));
        invokeEntry();
        if ("updateExamItem".equals(entry)) {
            verify(relationMapper, never()).insertSelective(any(DictFeeExam.class));
            assertPatientResultId(OLD_ID);
        } else {
            assertPersistedIds(OLD_ID);
        }
        verify(examMapper, never()).insertSelective(any(DictExamItem.class));
    }

    @Test
    public void nextImportMustReuseTheNewlyLinkedItem() {
        invokeEntry();
        assertPersistedIds(NEW_ID);
        when(examMapper.selectByDeptAndFeeAndExam(2, 398, ITEM_NAME)).thenReturn(Collections.singletonList(inserted));
        when(examMapper.selectByExample(any(Example.class))).thenReturn(Collections.singletonList(inserted));
        DictFeeExam relation = new DictFeeExam();
        relation.setIdExamItem(NEW_ID);
        relation.setIdFeeItem(398);
        when(relationMapper.selectOneByExample(any(Example.class))).thenReturn(relation);
        when(relationMapper.selectByExample(any(Example.class))).thenReturn(Collections.singletonList(relation));
        invokeEntry();
        verify(examMapper, times(1)).insertSelective(any(DictExamItem.class));
        verify(relationMapper, times(1)).insertSelective(any(DictFeeExam.class));
        ArgumentCaptor<VocaPatientExamItem> results = ArgumentCaptor.forClass(VocaPatientExamItem.class);
        verify(patientExamMapper, times(2)).insertSelective(results.capture());
        assertThat(results.getAllValues()).extracting(VocaPatientExamItem::getIdExamItem)
                .containsExactly(NEW_ID, NEW_ID);
    }

    @Test
    public void failedInsertMustNotCreateRelationsOrPatientResults() {
        insertCount = 0;
        assertInvalidInsertRejected();
    }

    @Test
    public void missingGeneratedIdMustNotFallBackToAnOldItem() {
        returnGeneratedId = false;
        assertInvalidInsertRejected();
    }

    private void assertInvalidInsertRejected() {
        assertThatThrownBy(this::invokeEntry).isInstanceOf(MyBusinessException.class);
        verify(relationMapper, never()).insertSelective(any(DictFeeExam.class));
        verify(patientExamMapper, never()).insertSelective(any(VocaPatientExamItem.class));
    }

    private void assertPersistedIds(int expectedId) {
        ArgumentCaptor<DictFeeExam> relation = ArgumentCaptor.forClass(DictFeeExam.class);
        verify(relationMapper).insertSelective(relation.capture());
        assertThat(relation.getValue().getIdFeeItem()).isEqualTo(398);
        assertThat(relation.getValue().getIdExamItem()).isEqualTo(expectedId);
        assertPatientResultId(expectedId);
    }

    private void assertPatientResultId(int expectedId) {
        ArgumentCaptor<VocaPatientExamItem> result = ArgumentCaptor.forClass(VocaPatientExamItem.class);
        verify(patientExamMapper).insertSelective(result.capture());
        assertThat(result.getValue().getIdExamItem()).isEqualTo(expectedId);
        assertThat(result.getValue().getIdPatientFeeItem()).isEqualTo(700);
        assertThat(result.getValue().getExamItemValue()).isEqualTo("2.1");
    }

    private void invokeEntry() {
        try {
            List<Object> args = new ArrayList<>(Arrays.asList(100, fee, Collections.singletonList(request), department));
            if (method.getParameterCount() == 5) args.add(patientFee);
            method.invoke(service, args.toArray());
        } catch (InvocationTargetException exception) {
            Throwable cause = exception.getCause();
            if (cause instanceof RuntimeException) throw (RuntimeException) cause;
            throw new AssertionError(cause);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }
}
