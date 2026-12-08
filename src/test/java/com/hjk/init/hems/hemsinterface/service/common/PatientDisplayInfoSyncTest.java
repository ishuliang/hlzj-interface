package com.hjk.init.hems.hemsinterface.service.common;

import com.hjk.init.hems.hemsinterface.domain.bo.PatientInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.tr.DictUser;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatient;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientExtend;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictUserMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocaPatientExtendMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocapatientMapper;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;
import tk.mybatis.mapper.entity.Config;
import tk.mybatis.mapper.mapperhelper.EntityHelper;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class PatientDisplayInfoSyncTest {
    private final VocapatientMapper patients = mock(VocapatientMapper.class);
    private final VocaPatientExtendMapper extendsMapper = mock(VocaPatientExtendMapper.class);
    private final DictUserMapper users = mock(DictUserMapper.class);
    private final PatientDisplayInfoSync sync = new PatientDisplayInfoSync();
    private PatientInfoRequest source;
    private VocaPatient patient;
    private VocaPatientExtend extend;

    @Before
    public void setUp() {
        EntityHelper.initEntityNameMap(DictUser.class, new Config());
        ReflectionTestUtils.setField(sync, "vocapatientMapper", patients);
        ReflectionTestUtils.setField(sync, "vocaPatientExtendMapper", extendsMapper);
        ReflectionTestUtils.setField(sync, "dictUserMapper", users);
        when(patients.updatePatientDisplayInfo(any())).thenReturn(1);
        when(extendsMapper.updatePatientPhysicalInfo(any())).thenReturn(1);
        when(extendsMapper.insertSelective(any())).thenReturn(1);
        DictUser user = new DictUser();
        user.setIdUser(700);
        user.setThirdIdUser("20");
        user.setUsername("改名后的用户");
        when(users.selectByExample(any())).thenReturn(Collections.singletonList(user));
        source = new PatientInfoRequest();
        source.setPatientDisplayInfoFromWj(true);
        source.setPhysicalInfoPresent(true);
        source.setRegisterName("登记时姓名");
        source.setRegisterUserId("20");
        source.setTaskName("年度体检");
        source.setPhysicalTypes("physical:types:A");
        source.setPhysicalTypesName("健康体检");
        patient = new VocaPatient();
        patient.setIdPatient(42);
        patient.setIdRegister(700);
        patient.setRegisterName("登记时姓名");
        patient.setTaskName("年度体检");
        patient.setIdTask(99);
        patient.setIsState("8");
        extend = new VocaPatientExtend().setIdPatient(42)
                .setPhysicalTypes("physical:types:A").setPhysicalTypeName("健康体检");
        when(extendsMapper.selectOne(any())).thenReturn(extend);
    }

    @Test
    public void newPatientUsesMappedTrIdAndSourceRegistrationName() {
        VocaPatient target = new VocaPatient();
        sync.applyToNewPatient(target, source);
        assertEquals(Integer.valueOf(700), target.getIdRegister());
        assertEquals("登记时姓名", target.getRegisterName());
        assertEquals("年度体检", target.getTaskName());
        assertNull(target.getIdTask());
        ArgumentCaptor<tk.mybatis.mapper.entity.Example> query =
                ArgumentCaptor.forClass(tk.mybatis.mapper.entity.Example.class);
        verify(users).selectByExample(query.capture());
        assertEquals("20", query.getValue().getOredCriteria().get(0).getAllCriteria().get(0).getValue());
    }

    @Test
    public void unchangedDisplayInfoDoesNotWrite() {
        assertFalse(sync.hasChanges(patient, source));
        sync.syncExisting(patient, source);
        verify(patients, never()).updatePatientDisplayInfo(any());
        verify(extendsMapper, never()).updatePatientPhysicalInfo(any());
    }

    @Test
    public void nameTaskAndTypeChangesOnlyWriteDisplayColumns() {
        patient.setRegisterName("common医院");
        patient.setIdRegister(-2);
        source.setTaskName("新任务");
        source.setPhysicalTypes("physical:types:B");
        source.setPhysicalTypesName("入职体检");
        assertTrue(sync.hasChanges(patient, source));
        sync.syncExisting(patient, source);
        ArgumentCaptor<VocaPatient> update = ArgumentCaptor.forClass(VocaPatient.class);
        verify(patients).updatePatientDisplayInfo(update.capture());
        assertEquals(Integer.valueOf(42), update.getValue().getIdPatient());
        assertEquals(Integer.valueOf(700), update.getValue().getIdRegister());
        assertNull(update.getValue().getIsState());
        assertNull(update.getValue().getIdTask());
        assertNull(update.getValue().getThirdReportMd5());
        assertEquals("8", patient.getIsState());
        assertEquals(Integer.valueOf(99), patient.getIdTask());
        assertEquals("新任务", patient.getTaskName());
        ArgumentCaptor<VocaPatientExtend> physical = ArgumentCaptor.forClass(VocaPatientExtend.class);
        verify(extendsMapper).updatePatientPhysicalInfo(physical.capture());
        assertEquals("physical:types:B", physical.getValue().getPhysicalTypes());
        assertEquals("入职体检", physical.getValue().getPhysicalTypeName());
    }

    @Test
    public void missingMappingClearsWrongIdAndRetriesWhenDictionaryArrives() {
        when(users.selectByExample(any())).thenReturn(Collections.emptyList());
        patient.setIdRegister(-2);
        sync.syncExisting(patient, source);
        assertNull(patient.getIdRegister());
        assertEquals("登记时姓名", patient.getRegisterName());
        DictUser mapped = new DictUser();
        mapped.setIdUser(701);
        when(users.selectByExample(any())).thenReturn(Collections.singletonList(mapped));
        assertTrue(sync.hasChanges(patient, source));
        sync.syncExisting(patient, source);
        assertEquals(Integer.valueOf(701), patient.getIdRegister());
    }

    @Test
    public void ambiguousMappingDoesNotChooseArbitraryUser() {
        when(users.selectByExample(any())).thenReturn(Arrays.asList(new DictUser(), new DictUser()));
        sync.syncExisting(patient, source);
        assertNull(patient.getIdRegister());
        assertEquals("登记时姓名", patient.getRegisterName());
    }

    @Test
    public void missingSourceRegistrarAndCancelledTaskExplicitlyClearOldValues() {
        source.setRegisterUserId(null);
        source.setRegisterName(" ");
        source.setTaskName(null);
        sync.syncExisting(patient, source);
        ArgumentCaptor<VocaPatient> update = ArgumentCaptor.forClass(VocaPatient.class);
        verify(patients).updatePatientDisplayInfo(update.capture());
        assertNull(update.getValue().getRegisterName());
        assertNull(update.getValue().getIdRegister());
        assertNull(update.getValue().getTaskName());
        verify(users, never()).selectByExample(any());
    }

    @Test
    public void missingSourceExtendPreservesTargetType() {
        source.setPhysicalInfoPresent(false);
        source.setPhysicalTypes(null);
        source.setPhysicalTypesName(null);
        assertFalse(sync.hasChanges(patient, source));
        sync.syncExisting(patient, source);
        verify(extendsMapper, never()).selectOne(any());
        verify(extendsMapper, never()).updatePatientPhysicalInfo(any());
    }

    @Test
    public void presentButEmptySourceTypeClearsBothColumns() {
        source.setPhysicalTypes(null);
        source.setPhysicalTypesName(null);
        assertTrue(sync.hasChanges(patient, source));
        sync.syncExisting(patient, source);
        ArgumentCaptor<VocaPatientExtend> update = ArgumentCaptor.forClass(VocaPatientExtend.class);
        verify(extendsMapper).updatePatientPhysicalInfo(update.capture());
        assertNull(update.getValue().getPhysicalTypes());
        assertNull(update.getValue().getPhysicalTypeName());
    }

    @Test
    public void missingTargetExtendIsCreatedForExistingPatient() {
        when(extendsMapper.selectOne(any())).thenReturn(null);
        assertTrue(sync.hasChanges(patient, source));
        sync.syncExisting(patient, source);
        ArgumentCaptor<VocaPatientExtend> inserted = ArgumentCaptor.forClass(VocaPatientExtend.class);
        verify(extendsMapper).insertSelective(inserted.capture());
        assertEquals(Integer.valueOf(42), inserted.getValue().getIdPatient());
        assertEquals("健康体检", inserted.getValue().getPhysicalTypeName());
    }

    @Test
    public void otherImportSourcesCannotClearFieldsTheyDidNotSupply() {
        source.setPatientDisplayInfoFromWj(null);
        assertFalse(sync.hasChanges(patient, source));
        sync.syncExisting(patient, source);
        sync.applyToNewPatient(patient, source);
        verifyZeroInteractions(patients, extendsMapper, users);
        assertEquals("年度体检", patient.getTaskName());
    }

    @Test(expected = IllegalStateException.class)
    public void failedUpdateMustNotBeReportedAsSuccess() {
        source.setTaskName("新任务");
        when(patients.updatePatientDisplayInfo(any())).thenReturn(0);
        sync.syncExisting(patient, source);
    }
}
