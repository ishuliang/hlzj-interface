package com.hjk.init.hems.hemsinterface.service.shijitan.kangping;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hjk.init.hems.hemsinterface.domain.bo.DeptInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.DeptItemCheckUrl;
import com.hjk.init.hems.hemsinterface.domain.bo.HealthGuidance;
import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;
import org.junit.Before;
import org.springframework.core.io.FileSystemResource;
import com.hjk.init.hems.hemsinterface.domain.bo.PatientInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ExamItemInfoRequest;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpDictDepartMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpDictExamItemMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpDictFeeItemMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpPatientDeptItemCheckUrlMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpVocaPatientConclusionMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpVocaPatientDepartMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpVocaPatientExamItemMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpVocaPatientFeeItemMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpVocaPatientMapper;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.transaction.support.TransactionTemplate;
import org.junit.Test;
import static org.assertj.core.api.Assertions.*;

public class KangpingReportWriterTest {
    private PatientInfoRequest patient;
    private Runnable save;
    private JdbcTemplate jdbc;

    @Before
    public void setUp() throws Exception {
        DriverManagerDataSource ds = new DriverManagerDataSource("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        new ResourceDatabasePopulator(new ClassPathResource("shijitan/kangping-tr-base.sql"),
                new FileSystemResource("docs/shijitan/kangping-department-attachments-mysql.sql")).execute(ds);
        SqlSessionFactoryBean factory = new SqlSessionFactoryBean();
        factory.setDataSource(ds);
        factory.setMapperLocations(new PathMatchingResourcePatternResolver().getResources("classpath*:/mapper/tr/shijitan/*.xml"));
        SqlSessionTemplate session = new SqlSessionTemplate(factory.getObject());
        ObjectMapper json = new ObjectMapper();
        patient = json.treeToValue(json.readTree(
                new ClassPathResource("shijitan/patient-info-response.json").getURL()).path("rsp").path("rows").get(0),
                PatientInfoRequest.class);
        TransactionTemplate tx = new TransactionTemplate(new DataSourceTransactionManager(ds));
        KangpingReportWriter writer = new KangpingReportWriter(
                session.getMapper(KpVocaPatientMapper.class),
                session.getMapper(KpDictDepartMapper.class),
                session.getMapper(KpVocaPatientDepartMapper.class),
                session.getMapper(KpPatientDeptItemCheckUrlMapper.class),
                session.getMapper(KpDictFeeItemMapper.class),
                session.getMapper(KpVocaPatientFeeItemMapper.class),
                session.getMapper(KpDictExamItemMapper.class),
                session.getMapper(KpVocaPatientExamItemMapper.class),
                session.getMapper(KpVocaPatientConclusionMapper.class));
        save = () -> tx.execute(s -> { writer.save(patient); return null; });
        jdbc = new JdbcTemplate(ds);
    }

    @Test
    public void upsertsSupportedColumnsAndRollsBack() {
        save.run();
        save.run();
        assertThat(jdbc.queryForObject("select count(*) from VocaPatient", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select UnitDepartName from VocaPatient", String.class)).isEqualTo("国防司");
        assertThat(jdbc.queryForObject("select GroupName from VocaPatient", String.class)).isEqualTo("男组");
        assertThat(jdbc.queryForObject("select FirstExamCode from VocaPatient", String.class)).isEqualTo("D001");
        assertThat(jdbc.queryForObject("select firstExamlTime from VocaPatient", String.class)).isEqualTo("2026-12-04 10:00:00");
        assertThat(jdbc.queryForObject("select FinalExamCode from VocaPatient", String.class)).isEqualTo("D002");
        assertThat(jdbc.queryForObject("select fianlExamTime from VocaPatient", String.class)).isEqualTo("2026-12-04 11:00:00");
        assertThat(jdbc.queryForObject("select count(*) from VocaPatientDepart", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from VocaPatientFeeItem", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from VocaPatientExamItem", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select DiagnosticResult from VocaPatientExamItem", String.class)).isEqualTo("影像所见");
        assertThat(jdbc.queryForObject("select conclusion from VocaPatientExamItem", String.class)).isEqualTo("检查项小结");
        assertThat(jdbc.queryForObject("select healthProblemType from VocaPatientConclusion", String.class)).isEqualTo("问题类型");
        jdbc.update("insert into VocaPatientConclusion (ID_Patient, Conclusion_Name, Suggest) values (1, 'manual', 'keep')");
        patient.setPatientName("Updated");
        patient.getDeptInfos().get(0).getFeeItemInfos().get(0).getExamItemInfos().get(0).setExamItemValue("changed");
        save.run();
        assertThat(jdbc.queryForObject("select count(*) from VocaPatientConclusion", Integer.class)).isEqualTo(2);
        assertThat(jdbc.queryForObject("select ExamItemValue from VocaPatientExamItem", String.class)).isEqualTo("changed");
        patient.setPatientName("Rollback");
        ExamItemInfoRequest exam = patient.getDeptInfos().get(0).getFeeItemInfos().get(0).getExamItemInfos().get(0);
        exam.setExamItemId(null);
        exam.setRptItemCode(null);
        assertThatThrownBy(save::run).isInstanceOf(IllegalArgumentException.class);
        assertThat(jdbc.queryForObject("select PatientName from VocaPatient", String.class)).isEqualTo("Updated");
        assertThat(jdbc.queryForObject("select ExamItemValue from VocaPatientExamItem", String.class)).isEqualTo("changed");
        assertThat(jdbc.queryForObject("select count(*) from INFORMATION_SCHEMA.COLUMNS where TABLE_NAME='VOCAPATIENT'", Integer.class))
                .isEqualTo(23);
    }

    @Test
    public void omitsMissingConclusionTypeAndPreservesItOnUpdate() {
        jdbc.execute("alter table VocaPatientConclusion alter column healthProblemType set default 'db-default'");
        String sql = "select healthProblemType from VocaPatientConclusion";
        patient.getConclusionAndSuggest().get(0).setType(null);
        save.run();
        assertThat(jdbc.queryForObject(sql, String.class)).isEqualTo("db-default");

        patient.getConclusionAndSuggest().get(0).setType("reported-type");
        save.run();
        assertThat(jdbc.queryForObject(sql, String.class)).isEqualTo("reported-type");

        patient.getConclusionAndSuggest().get(0).setType(null);
        save.run();
        assertThat(jdbc.queryForObject(sql, String.class)).isEqualTo("reported-type");
    }

    @Test
    public void preservesConclusionAnalysisWhileGuidanceWritesArePaused() {
        String name = patient.getConclusionAndSuggest().get(0).getConclusionName();
        patient.setHealthGuidance(Collections.singletonList(new HealthGuidance(name, "incoming guidance", 1)));
        String sql = "select analysis from VocaPatientConclusion";
        save.run();
        assertThat(jdbc.queryForObject(sql, String.class)).isNull();
        jdbc.update("update VocaPatientConclusion set analysis = ?", "existing guidance");
        save.run();
        assertThat(jdbc.queryForObject(sql, String.class)).isEqualTo("existing guidance");
        patient.setHealthGuidance(null);
        save.run();
        assertThat(jdbc.queryForObject(sql, String.class)).isEqualTo("existing guidance");
    }

    @Test
    public void replacesAttachmentsOnlyForTheReportedPatientDepartment() {
        DeptInfoRequest dept = patient.getDeptInfos().get(0);
        DeptInfoRequest other = new DeptInfoRequest();
        other.setDeptCode("OTHER");
        other.setDeptName("Other");
        other.setDeptItemCheckUrls(dept.getDeptItemCheckUrls());
        patient.setDeptInfos(Arrays.asList(dept, other));
        save.run();
        String urls = "select a.DeptCheckFileUrl from PatientDeptItemCheckUrl a join VocaPatientDepart d "
                + "on d.ID_PatientDepart=a.ID_PatientDepart where d.thirdIdDepart=?";
        assertThat(jdbc.queryForList(urls, String.class, dept.getDeptCode())).containsExactly("/dept.pdf");
        patient.setDeptInfos(Collections.singletonList(dept));
        DeptItemCheckUrl first = dept.getDeptItemCheckUrls().get(0);
        first.setDeptCheckFileUrl("/updated.pdf");
        DeptItemCheckUrl second = new DeptItemCheckUrl();
        second.setDeptCheckFileUrl("/second.pdf");
        dept.setDeptItemCheckUrls(Arrays.asList(first, second));
        save.run();
        save.run();
        assertThat(jdbc.queryForList(urls, String.class, dept.getDeptCode()))
                .containsExactlyInAnyOrder("/updated.pdf", "/second.pdf");
        assertThat(jdbc.queryForObject("select DeptCheckFileName from PatientDeptItemCheckUrl "
                + "where DeptCheckFileUrl='/updated.pdf' and DeptCheckFileType='2'", String.class)).isEqualTo("科室报告");
        dept.setDeptItemCheckUrls(Collections.singletonList(new DeptItemCheckUrl()));
        assertThatThrownBy(save::run).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
        assertThat(jdbc.queryForList(urls, String.class, dept.getDeptCode()))
                .containsExactlyInAnyOrder("/updated.pdf", "/second.pdf");
        dept.setDeptItemCheckUrls(Collections.emptyList());
        save.run();
        assertThat(jdbc.queryForList(urls, String.class, dept.getDeptCode())).isEmpty();
        dept.setDeptItemCheckUrls(Collections.singletonList(first));
        save.run();
        dept.setDeptItemCheckUrls(null);
        save.run();
        assertThat(jdbc.queryForList(urls, String.class, dept.getDeptCode())).isEmpty();
        assertThat(jdbc.queryForList(urls, String.class, "OTHER")).containsExactly("/dept.pdf");
    }
}
