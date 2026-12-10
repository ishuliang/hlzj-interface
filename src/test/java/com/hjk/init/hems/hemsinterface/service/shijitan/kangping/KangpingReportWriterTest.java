package com.hjk.init.hems.hemsinterface.service.shijitan.kangping;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hjk.init.hems.hemsinterface.domain.bo.ConclusionAndSuggest;
import com.hjk.init.hems.hemsinterface.domain.bo.DeptInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.DeptItemCheckUrl;
import com.hjk.init.hems.hemsinterface.domain.bo.FeeItemInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.HealthGuidance;
import java.util.Arrays;
import java.util.Collections;
import java.util.function.IntConsumer;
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
    private IntConsumer saveWithPatientState;
    private JdbcTemplate jdbc;

    @Before
    public void setUp() throws Exception {
        DriverManagerDataSource ds = new DriverManagerDataSource(
                System.getenv("TR_TEST_DB_URL"), System.getenv("TR_TEST_DB_USERNAME"), System.getenv("TR_TEST_DB_PASSWORD"));
        ds.setDriverClassName("com.p6spy.engine.spy.P6SpyDriver");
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
        saveWithPatientState = state -> tx.execute(s -> { writer.save(patient, state); return null; });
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
    public void insertsPatientWithOnlyExamCode() {
        patient = new PatientInfoRequest();
        patient.setPatientCode("KP-001");
        save.run();

        String sql = "select PatientName, Phone, Age, RegisterTime from VocaPatient "
                + "where PatientCode=? and patientThirdCode=? and IS_State='5'";
        jdbc.queryForMap(sql, "KP-001", "KP-001").forEach((column, value) -> assertThat(value).as(column).isNull());
    }

    @Test
    public void writesMappedPatientStateOnInsertAndUpdate() {
        saveWithPatientState.accept(8);
        assertThat(jdbc.queryForObject("select IS_State from VocaPatient", Integer.class)).isEqualTo(8);

        saveWithPatientState.accept(3);
        assertThat(jdbc.queryForObject("select IS_State from VocaPatient", Integer.class)).isEqualTo(3);
    }

    @Test
    public void clearsExistingPatientFieldsWhenReportValuesAreBlankOrMissing() {
        patient.setFinalExamTime(" ");
        save.run();
        assertThat(jdbc.queryForObject("select FinalExamTime from VocaPatient", String.class))
                .isEqualTo(patient.getFianlExamTime());
        Integer id = jdbc.queryForObject("select ID_Patient from VocaPatient", Integer.class);
        String patientCode = patient.getPatientCode();
        patient = new PatientInfoRequest();
        patient.setPatientCode(patientCode);
        patient.setPatientName("  ");
        patient.setAge("");
        patient.setRegisterTime("  ");
        patient.setFianlExamTime("");
        save.run();

        assertThat(jdbc.queryForList("select ID_Patient from VocaPatient", Integer.class)).containsExactly(id);
        jdbc.queryForMap("select PatientName, Phone, Age, RegisterTime, OrgName, TaskName, "
                + "FinalExamTime, fianlExamTime from VocaPatient where ID_Patient=?", id)
                .forEach((column, value) -> assertThat(value).as(column).isNull());
    }

    @Test
    public void insertsBlankChildFieldsAsSqlNull() {
        clearChildFields();
        save.run();
        assertNullColumns("select DepartName, DepartType, BriefCode from DictDepart");
        assertNullColumns("select FeeItemName, BriefCode from DictFeeItem");
        assertNullColumns("select ExamItemName, BriefCode from DictExamItem");
        assertNullChildFields();
    }

    @Test
    public void clearsExistingChildFieldsOnRepeatedReport() {
        save.run();
        clearChildFields();
        save.run();
        assertNullChildFields();
    }

    private void clearChildFields() {
        DeptInfoRequest dept = patient.getDeptInfos().get(0);
        dept.setDeptName("  ");
        dept.setDepartType("");
        dept.setSummary(null);
        dept.setSummaryTime("  ");
        DeptItemCheckUrl attachment = dept.getDeptItemCheckUrls().get(0);
        attachment.setDeptCheckFileType("");
        attachment.setDeptCheckFileName("  ");
        FeeItemInfoRequest fee = dept.getFeeItemInfos().get(0);
        fee.setFeeItemName(" ");
        fee.setDescribe(null);
        fee.setCheckDate(" ");
        ExamItemInfoRequest exam = fee.getExamItemInfos().get(0);
        exam.setExamItemName("");
        exam.setExamItemValue(" ");
        exam.setExamItemOperateTime("  ");
        exam.setUnit(null);
        patient.getConclusionAndSuggest().get(0).setConclusionOrder(null);
    }

    private void assertNullChildFields() {
        assertNullColumns("select DepartName, Summary, SummaryTime from VocaPatientDepart");
        assertNullColumns("select FeeItemName, Note, ExamineTime from VocaPatientFeeItem");
        assertNullColumns("select ExamItemName, ExamItemValue, OperateTime, Unit from VocaPatientExamItem");
        assertNullColumns("select DeptCheckFileType, DeptCheckFileName from PatientDeptItemCheckUrl");
        assertNullColumns("select DisplayOrder from VocaPatientConclusion");
    }

    private void assertNullColumns(String sql) {
        jdbc.queryForMap(sql).forEach((column, value) -> assertThat(value).as(column).isNull());
    }

    @Test
    public void usesFallbackCodeToUpdateExistingExam() {
        ExamItemInfoRequest exam = patient.getDeptInfos().get(0).getFeeItemInfos().get(0).getExamItemInfos().get(0);
        exam.setExamItemId(" ");
        exam.setRptItemCode("ALT-01");
        save.run();
        String sql = "select thirdItemCode from VocaPatientExamItem";
        assertThat(jdbc.queryForObject(sql, String.class)).isEqualTo("ALT-01");
        jdbc.update("update VocaPatientExamItem set thirdItemCode=null");
        exam.setExamItemValue("");
        save.run();
        save.run();
        assertThat(jdbc.queryForList(sql, String.class)).containsExactly("ALT-01");
        assertNullColumns("select ExamItemValue from VocaPatientExamItem");
    }

    @Test
    public void reusesConclusionWithBlankNameAndSuggestion() {
        ConclusionAndSuggest conclusion = patient.getConclusionAndSuggest().get(0);
        conclusion.setConclusionName("  ");
        conclusion.setSuggest("");
        save.run();
        assertNullColumns("select Conclusion_Name, Suggest from VocaPatientConclusion");
        conclusion.setConclusionName(null);
        conclusion.setSuggest(null);
        conclusion.setType("updated");
        save.run();
        assertThat(jdbc.queryForList("select healthProblemType from VocaPatientConclusion", String.class))
                .containsExactly("updated");
    }

    @Test
    public void defaultsMissingConclusionTypeToTwoOnInsertAndUpdate() {
        String sql = "select healthProblemType from VocaPatientConclusion";
        patient.getConclusionAndSuggest().get(0).setType(null);
        save.run();
        assertThat(jdbc.queryForObject(sql, String.class)).isEqualTo("2");

        patient.getConclusionAndSuggest().get(0).setType("reported-type");
        save.run();
        assertThat(jdbc.queryForObject(sql, String.class)).isEqualTo("reported-type");

        patient.getConclusionAndSuggest().get(0).setType("  ");
        save.run();
        assertThat(jdbc.queryForObject(sql, String.class)).isEqualTo("2");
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
    public void updatesAttachmentsWithoutDeletingExistingRows() {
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
        assertThat(jdbc.queryForObject("select count(*) from PatientDeptItemCheckUrl where ID_PatientDepart = "
                + "(select ID_PatientDepart from VocaPatientDepart where thirdIdDepart='" + dept.getDeptCode() + "')", Integer.class))
                .isEqualTo(2);
        dept.setDeptItemCheckUrls(Collections.singletonList(new DeptItemCheckUrl()));
        assertThatThrownBy(save::run).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("科室附件链接");
        assertThat(jdbc.queryForList(urls, String.class, dept.getDeptCode()))
                .containsExactlyInAnyOrder("/updated.pdf", "/second.pdf");
        dept.setDeptItemCheckUrls(Collections.emptyList());
        save.run();
        assertThat(jdbc.queryForList(urls, String.class, dept.getDeptCode()))
                .containsExactlyInAnyOrder("/updated.pdf", "/second.pdf");
        dept.setDeptItemCheckUrls(Collections.singletonList(first));
        save.run();
        dept.setDeptItemCheckUrls(null);
        save.run();
        assertThat(jdbc.queryForList(urls, String.class, dept.getDeptCode()))
                .containsExactlyInAnyOrder("/updated.pdf", "/second.pdf");
        assertThat(jdbc.queryForList(urls, String.class, "OTHER")).containsExactly("/dept.pdf");
    }
}
