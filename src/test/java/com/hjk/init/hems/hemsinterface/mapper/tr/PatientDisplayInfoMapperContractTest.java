package com.hjk.init.hems.hemsinterface.mapper.tr;

import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatient;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientExtend;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.scripting.xmltags.XMLLanguageDriver;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.type.JdbcType;
import org.junit.Test;

import static org.junit.Assert.*;

public class PatientDisplayInfoMapperContractTest {
    @Test
    public void patientUpdateExplicitlyBindsNullsAndDoesNotWriteReportOrTaskId() throws Exception {
        Update update = VocapatientMapper.class.getMethod("updatePatientDisplayInfo", VocaPatient.class)
                .getAnnotation(Update.class);
        VocaPatient patient = new VocaPatient();
        patient.setIdPatient(42);
        BoundSql sql = new XMLLanguageDriver().createSqlSource(new Configuration(),
                String.join(" ", update.value()), VocaPatient.class).getBoundSql(patient);
        assertEquals("UPDATE VocaPatient SET RegisterName = ?, ID_Register = ?, TaskName = ? WHERE ID_Patient = ?",
                sql.getSql().replaceAll("\\s+", " "));
        assertEquals(4, sql.getParameterMappings().size());
        assertEquals("registerName", sql.getParameterMappings().get(0).getProperty());
        assertEquals(JdbcType.VARCHAR, sql.getParameterMappings().get(0).getJdbcType());
        assertEquals("idRegister", sql.getParameterMappings().get(1).getProperty());
        assertEquals(JdbcType.INTEGER, sql.getParameterMappings().get(1).getJdbcType());
        assertEquals("taskName", sql.getParameterMappings().get(2).getProperty());
    }

    @Test
    public void physicalTypeUpdateKeepsCodeAndNameTogetherIncludingNulls() throws Exception {
        Update update = VocaPatientExtendMapper.class.getMethod("updatePatientPhysicalInfo", VocaPatientExtend.class)
                .getAnnotation(Update.class);
        BoundSql sql = new XMLLanguageDriver().createSqlSource(new Configuration(),
                String.join(" ", update.value()), VocaPatientExtend.class)
                .getBoundSql(new VocaPatientExtend().setIdPatient(42));
        assertEquals("UPDATE VocaPatientExtend SET PhysicalTypes = ?, PhysicalTypeName = ? WHERE ID_Patient = ?",
                sql.getSql().replaceAll("\\s+", " "));
        assertEquals(3, sql.getParameterMappings().size());
        assertEquals("physicalTypes", sql.getParameterMappings().get(0).getProperty());
        assertEquals("physicalTypeName", sql.getParameterMappings().get(1).getProperty());
        assertEquals(JdbcType.VARCHAR, sql.getParameterMappings().get(1).getJdbcType());
    }
}
