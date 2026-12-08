package com.hjk.init.hems.hemsinterface.service.common;

import com.hjk.init.hems.hemsinterface.domain.bo.PatientInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewExamData;
import com.hjk.init.hems.hemsinterface.domain.tr.*;
import com.hjk.init.hems.hemsinterface.mapper.tr.*;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;
import tk.mybatis.mapper.entity.Config;
import tk.mybatis.mapper.mapperhelper.EntityHelper;

import java.util.Collections;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class PatientExamResultDataEntryDisplaySyncTest {
    private PatientExamResultDataEntry entry;
    private VocapatientMapper patients;
    private VocaPatientExtendMapper extendsMapper;
    private VocapatientconclusionMapper conclusions;
    private PatientInfoRequest request;
    private VocaPatient existing;

    @Before
    public void setUp() {
        EntityHelper.initEntityNameMap(VocaPatient.class, new Config());
        EntityHelper.initEntityNameMap(VocaPatientExtend.class, new Config());
        EntityHelper.initEntityNameMap(DictUser.class, new Config());
        entry = new PatientExamResultDataEntry();
        patients = mock(VocapatientMapper.class);
        extendsMapper = mock(VocaPatientExtendMapper.class);
        conclusions = mock(VocapatientconclusionMapper.class);
        DictUserMapper users = mock(DictUserMapper.class);
        DictUser mapped = new DictUser();
        mapped.setIdUser(700);
        when(users.selectByExample(any())).thenReturn(Collections.singletonList(mapped));
        when(patients.updatePatientDisplayInfo(any())).thenReturn(1);
        when(extendsMapper.updatePatientPhysicalInfo(any())).thenReturn(1);
        when(extendsMapper.insertSelective(any())).thenReturn(1);
        when(extendsMapper.selectOne(any())).thenReturn(new VocaPatientExtend()
                .setIdPatient(42).setPhysicalTypes("A").setPhysicalTypeName("健康体检"));
        PatientDisplayInfoSync sync = new PatientDisplayInfoSync();
        ReflectionTestUtils.setField(sync, "vocapatientMapper", patients);
        ReflectionTestUtils.setField(sync, "vocaPatientExtendMapper", extendsMapper);
        ReflectionTestUtils.setField(sync, "dictUserMapper", users);
        ReflectionTestUtils.setField(entry, "patientDisplayInfoSync", sync);
        ReflectionTestUtils.setField(entry, "vocapatientMapper", patients);
        ReflectionTestUtils.setField(entry, "vocaPatientExtendMapper", extendsMapper);
        ReflectionTestUtils.setField(entry, "vocapatientconclusionMapper", conclusions);
        ReportViewExamData source = new ReportViewExamData();
        source.setPatientCode("P001");
        source.setPatientName("测试人员");
        source.setAge("30");
        source.setSex("1");
        source.setRegisterName("体软登记员");
        source.setRegisterUserId("20");
        source.setTaskName("年度体检");
        source.setPhysicalTypes("A");
        source.setPhysicalTypeName("健康体检");
        source.setPhysicalInfoPresent(true);
        request = ReflectionTestUtils.invokeMethod(entry, "buildPatientInfoRequest", source);
        request.setDeptInfos(Collections.emptyList());
        existing = new VocaPatient();
        existing.setIdPatient(42);
        existing.setPatientThirdCode("P001");
        existing.setRegisterName("common医院");
        existing.setIdRegister(-2);
        existing.setIsState("8");
        existing.setThirdReportMd5(PatientExamResultDataEntry.prefixedMd5(
                PatientExamResultDataEntry.buildStableDeptInfoMd5(request.getDeptInfos())));
        when(patients.selectOneByExample(any())).thenReturn(existing);
    }

    @Test
    public void unchangedReportMustNotSkipChangedRegistrar() {
        assertTrue("基础资料变化不能被分科 MD5 拦截", shouldSync());
    }

    @Test
    public void unchangedMd5UpdatesOnlyDisplayInfoWithoutReportReimport() throws Exception {
        String md5 = existing.getThirdReportMd5();
        entry.importPatientResult(request);
        assertEquals("体软登记员", existing.getRegisterName());
        assertEquals(Integer.valueOf(700), existing.getIdRegister());
        assertEquals("年度体检", existing.getTaskName());
        assertEquals("8", existing.getIsState());
        assertEquals(md5, existing.getThirdReportMd5());
        verify(patients).updatePatientDisplayInfo(any());
        verify(patients, never()).updateByPrimaryKeySelective(any());
        verifyZeroInteractions(conclusions);
        assertFalse(shouldSync());
    }

    @Test
    public void taskOnlyChangeIsSelectedAndPersisted() throws Exception {
        alignPatient();
        request.setTaskName("新任务");
        assertTrue(shouldSync());
        entry.importPatientResult(request);
        assertEquals("新任务", existing.getTaskName());
    }

    @Test
    public void physicalTypeOnlyChangeIsSelectedAndPersisted() throws Exception {
        alignPatient();
        request.setPhysicalTypesName("入职体检");
        assertTrue(shouldSync());
        entry.importPatientResult(request);
        verify(extendsMapper).updatePatientPhysicalInfo(any());
        verify(patients, never()).updatePatientDisplayInfo(any());
        verifyZeroInteractions(conclusions);
    }

    @Test
    public void md5BackfillAndUpgradeStillSynchronizeDisplayInfo() throws Exception {
        for (String md5 : new String[]{null,
                PatientExamResultDataEntry.buildStableDeptInfoMd5(request.getDeptInfos())}) {
            existing.setThirdReportMd5(md5);
            existing.setRegisterName("common医院");
            assertTrue(shouldSync());
            entry.importPatientResult(request);
            assertEquals("体软登记员", existing.getRegisterName());
        }
        verify(patients, times(2)).updatePatientDisplayInfo(any());
        verify(patients, times(2)).updateByPrimaryKeySelective(any());
        verifyZeroInteractions(conclusions);
    }

    @Test
    public void completedReportWithSameStateStillSynchronizesDisplayInfo() throws Exception {
        entry.importPatientResultWithState(request, 8);
        assertEquals("体软登记员", existing.getRegisterName());
        assertEquals("8", existing.getIsState());
        verify(patients).updatePatientDisplayInfo(any());
        verify(patients, never()).updateByPrimaryKeySelective(any());
        verifyZeroInteractions(conclusions);
    }

    @Test
    public void rerunningAndQueuedReportsRemainUntouched() throws Exception {
        for (int flag : new int[]{0, 1}) {
            existing.setCanPushReport(flag == 0 ? 1 : 0);
            existing.setIsRunning(flag == 1 ? 1 : 0);
            assertFalse(shouldSync());
            entry.importPatientResult(request);
            entry.importPatientResultWithState(request, 8);
        }
        verify(patients, never()).updatePatientDisplayInfo(any());
        verifyZeroInteractions(extendsMapper, conclusions);
    }

    @Test
    public void newPatientPersistsDisplayInfoWithMappedRegistrar() {
        when(patients.insertWithId(any())).thenAnswer(invocation -> {
            ((VocaPatient) invocation.getArgument(0)).setIdPatient(43);
            return 1;
        });
        VocaPatient inserted = ReflectionTestUtils.invokeMethod(entry, "savePatientInfo", request);
        assertEquals(Integer.valueOf(700), inserted.getIdRegister());
        assertEquals("体软登记员", inserted.getRegisterName());
        assertEquals("年度体检", inserted.getTaskName());
        assertNull(inserted.getIdTask());
        ArgumentCaptor<VocaPatientExtend> extend = ArgumentCaptor.forClass(VocaPatientExtend.class);
        verify(extendsMapper).insertSelective(extend.capture());
        assertEquals("健康体检", extend.getValue().getPhysicalTypeName());
    }

    @Test
    public void repeatedUnchangedDisplayDoesNotTriggerWrite() throws Exception {
        alignPatient();
        assertFalse(shouldSync());
        entry.importPatientResult(request);
        verify(patients, never()).updatePatientDisplayInfo(any());
        verify(extendsMapper, never()).updatePatientPhysicalInfo(any());
    }

    private boolean shouldSync() {
        return ReflectionTestUtils.invokeMethod(entry, "shouldSyncPatientResult", request);
    }

    private void alignPatient() {
        existing.setRegisterName(request.getRegisterName());
        existing.setIdRegister(700);
        existing.setTaskName(request.getTaskName());
    }
}
