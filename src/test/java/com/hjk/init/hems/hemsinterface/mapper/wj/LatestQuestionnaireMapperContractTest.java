package com.hjk.init.hems.hemsinterface.mapper.wj;

import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.scripting.xmltags.XMLLanguageDriver;
import org.apache.ibatis.session.Configuration;
import org.junit.Test;

import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;

public class LatestQuestionnaireMapperContractTest {

    @Test
    public void selectsOneSourceInstanceBeforeJoiningItsAnswers() throws Exception {
        String sql = latestSql().getSql().replaceAll("\\s+", " ");
        assertThat(sql).contains("SELECT TOP 1", "vp.PatientCode = ?",
                "vp.ID_Patient = vpssm.id_patient", "EXISTS (SELECT 1",
                "vpssm.id_patientSSM DESC");
        assertThat(sql.indexOf("SELECT TOP 1")).isLessThan(sql.indexOf("INNER JOIN VocapatientSSMdetail"));
        assertThat(sql).doesNotContain("IS_Finished", "TRY_CONVERT", "vpssm.PatientCode =");
        assertThat(latestSql().getParameterMappings()).hasSize(1);
        assertThat(latestSql().getParameterMappings().get(0).getProperty()).isEqualTo("patientCode");
    }

    @Test
    public void keepsOriginalTimeAndQuestionTypesAndOrdersAnswersDeterministically() throws Exception {
        String sql = latestSql().getSql().replaceAll("\\s+", " ");
        assertThat(sql).contains("ISDATE(vpssm.Create_time)", "AS createTime", "AS ansType",
                "AS displayOrder", "subject.ans_type = 0", "vpssmd.is_selected = 1",
                "vpssmd.id_patientssmdetail");
    }

    private BoundSql latestSql() throws Exception {
        Select select = WjQuestionnaireMapper.class.getMethod("queryLatestQuestionnaireData", String.class)
                .getAnnotation(Select.class);
        return new XMLLanguageDriver().createSqlSource(new Configuration(),
                String.join(" ", select.value()), String.class)
                .getBoundSql(Collections.singletonMap("patientCode", "questionnaire-contract"));
    }
}
