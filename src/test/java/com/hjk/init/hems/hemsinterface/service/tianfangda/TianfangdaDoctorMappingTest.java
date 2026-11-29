package com.hjk.init.hems.hemsinterface.service.tianfangda;

import com.hjk.init.hems.hemsinterface.domain.bo.ExaminationFormImportBO;
import com.hjk.init.hems.hemsinterface.domain.tr.*;
import com.hjk.init.hems.hemsinterface.mapper.tr.*;
import com.hjk.init.hems.hemsinterface.service.tianfangda.impl.ExamDataServiceImpl;
import org.junit.Before;
import org.junit.Test;
import org.springframework.test.util.ReflectionTestUtils;
import tk.mybatis.mapper.entity.Config;
import tk.mybatis.mapper.entity.Example;
import tk.mybatis.mapper.mapperhelper.EntityHelper;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;

public class TianfangdaDoctorMappingTest {
    private ExamDataServiceImpl service;
    private VocapatientMapper patients;
    private DictUserMapper users;
    private VocaPatientExtendMapper extensions;

    @Before public void setup() {
        EntityHelper.initEntityNameMap(VocaPatient.class, new Config());
        EntityHelper.initEntityNameMap(DictUser.class, new Config());
        service = new ExamDataServiceImpl();
        patients = mock(VocapatientMapper.class);
        users = mock(DictUserMapper.class);
        extensions = mock(VocaPatientExtendMapper.class);
        ReflectionTestUtils.setField(service, "vocapatientMapper", patients);
        ReflectionTestUtils.setField(service, "dictUserMapper", users);
        ReflectionTestUtils.setField(service, "vocaPatientExtendMapper", extensions);

        when(patients.insertWithId(any())).thenAnswer(inv -> {
            ((VocaPatient) inv.getArgument(0)).setIdPatient(1000800); return 1;
        });
        when(extensions.insertSelective(any())).thenReturn(1);
    }

    private ExaminationFormImportBO input(String code) {
        ExaminationFormImportBO input = new ExaminationFormImportBO();
        input.setPatientCode("test-patient"); input.setPatientName("测试");
        input.setFirstExamCode(code); input.setFirstExamName("测试医生");
        return input;
    }
    private DictUser user(int id, String code) {
        DictUser user = new DictUser(); user.setIdUser(id);
        user.setThirdIdUser(code); user.setUsername("测试医生"); return user;
    }
    private void map(DictUser user) {
        when(users.selectByExample(any())).thenReturn(Collections.singletonList(user));
    }
    @Test public void leadingZeroCodeMustResolveToLocalId() {
        map(user(466, "005"));
        VocaPatient result = service.savePatientInfo(input("005"));
        assertThat(result.getIdFinalExam()).isEqualTo(466);
        org.mockito.ArgumentCaptor<Example> query = org.mockito.ArgumentCaptor.forClass(Example.class);
        verify(users).selectByExample(query.capture());
        assertThat(query.getValue().getOredCriteria().get(0).getAllCriteria().get(0).getValue()).isEqualTo("005");
        verify(users, never()).selectByPrimaryKey(any());
        assertThat(result.getFinalExamTime()).isNull();
    }
    @Test public void numericHospitalCodeMustNotBecomeLocalId() {
        map(user(469, "7846"));
        assertThat(service.savePatientInfo(input("7846")).getIdFinalExam()).isEqualTo(469);
    }
    @Test public void existingPatientMappingIsCorrectedWithoutChangingAuditState() {
        VocaPatient old = new VocaPatient(); old.setIdPatient(1000800);
        old.setIdFinalExam(7846); old.setIsState("5");
        when(patients.selectOneByExample(any())).thenReturn(old);
        map(user(469, "7846"));
        assertThat(service.savePatientInfo(input("7846")).getIdFinalExam()).isEqualTo(469);
        org.mockito.ArgumentCaptor<VocaPatient> update = org.mockito.ArgumentCaptor.forClass(VocaPatient.class);
        verify(patients).updateByPrimaryKeySelective(update.capture());
        assertThat(update.getValue().getIdFinalExam()).isEqualTo(469);
        assertThat(update.getValue().getIsState()).isNull();
        assertThat(update.getValue().getFinalExamTime()).isNull();
        assertThat(old.getIsState()).isEqualTo("5");
    }
    @Test public void blankCodePreservesExistingDoctor() {
        VocaPatient old = new VocaPatient(); old.setIdPatient(1000800); old.setIdFinalExam(469);
        when(patients.selectOneByExample(any())).thenReturn(old);
        assertThat(service.savePatientInfo(input(" ")).getIdFinalExam()).isEqualTo(469);
        verifyZeroInteractions(users);
        verify(patients, never()).updateByPrimaryKeySelective(any());
    }
    @Test public void missingNameCannotCreateOrGuessDoctor() {
        ExaminationFormImportBO input = input("7846"); input.setFirstExamName(null);
        when(users.selectByExample(any())).thenReturn(Collections.emptyList());
        assertThatThrownBy(() -> service.savePatientInfo(input)).hasMessageContaining("姓名为空");
        verify(users, never()).insertSelective(any());
    }
    @Test public void duplicateHospitalCodeIsRejected() {
        when(users.selectByExample(any())).thenReturn(Arrays.asList(user(466,"005"), user(470,"005")));
        assertThatThrownBy(() -> service.savePatientInfo(input("005"))).hasMessageContaining("多个本地用户");
        verify(patients, never()).insertWithId(any());
    }
    @Test public void unknownDoctorIsCreatedWithOriginalCode() {
        when(users.selectByExample(any())).thenReturn(Collections.emptyList());
        when(users.insertSelective(any())).thenAnswer(inv -> {
            DictUser created = inv.getArgument(0);
            assertThat(created.getThirdIdUser()).isEqualTo("005");
            created.setIdUser(466); return 1;
        });
        assertThat(service.savePatientInfo(input("005")).getIdFinalExam()).isEqualTo(466);
    }
    @Test public void auditedImportUsesSameMapping() {
        map(user(466, "005"));
        ExaminationFormImportBO input = input("005"); input.setFirstExamTime("2026-10-19 15:18:18");
        VocaPatient patient = new VocaPatient();
        ReflectionTestUtils.invokeMethod(service, "setFinalExam", input, patient);
        assertThat(patient.getIdFinalExam()).isEqualTo(466);
        assertThat(patient.getFinalExamTime()).isEqualTo(input.getFirstExamTime());
    }
}
