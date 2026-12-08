package com.hjk.init.hems.hemsinterface.mapper.tr;

import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientDangerValue;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.session.Configuration;
import org.junit.Before;
import org.junit.Test;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 防回归（Redmine #21859）：VocaPatientDangerValue 的 abnormalType 必须真正进入 SQL，
 * 否则视图里读到的异常分类依旧落不了库。
 * 这里直接解析仓库里的 mapper XML，校验列清单 / values / set 子句三者一致。
 */
public class VocaPatientDangerValueMapperContractTest {

    private static final String NAMESPACE =
            "com.hjk.init.hems.hemsinterface.mapper.tr.VocaPatientDangerValueMapper";

    private Configuration configuration;

    @Before
    public void setUp() throws Exception {
        configuration = new Configuration();
        String resource = "mapper/tr/VocaPatientDangerValueMapper.xml";
        try (InputStream input = Resources.getResourceAsStream(resource)) {
            new XMLMapperBuilder(input, configuration, resource, configuration.getSqlFragments()).parse();
        }
    }

    @Test
    public void batchInsertShouldWriteAbnormalTypeColumnWithAlignedValues() {
        VocaPatientDangerValue entity = new VocaPatientDangerValue();
        entity.setIdPatient(1001);
        entity.setExamItemName("胸部CT低剂量平扫+三维成像");
        entity.setAbnormalType("B类");

        BoundSql boundSql = boundSql("batchInsert", namedListParam(entity));
        String sql = normalize(boundSql.getSql());

        assertEquals("insert into VocaPatientDangerValue "
                        + "(idPatient, departName, examItemName, dangerDescription, suggest, dangerValue, abnormalType, "
                        + "creator, createTime, updater, updateTime, isDeleted) "
                        + "values ( ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ? )",
                sql);
        assertEquals("列清单与 values 必须一一对应", 12, boundSql.getParameterMappings().size());
        assertTrue("foreach 必须绑定 item.abnormalType",
                parameterProperties(boundSql).contains("__frch_item_0.abnormalType"));
        assertTrue("foreach 必须绑定 item.examItemName",
                parameterProperties(boundSql).contains("__frch_item_0.examItemName"));
    }

    /**
     * 视图不一定返回检查项目名（ExamItemName）。缺失时必须写成 NULL 且不抛异常，
     * 否则一次取不到值就会让整批危急值同步失败。
     */
    @Test
    public void batchInsertShouldTolerateMissingExamItemName() {
        VocaPatientDangerValue entity = new VocaPatientDangerValue();
        entity.setIdPatient(1002);
        entity.setAbnormalType("A类");
        // examItemName 故意不设置

        BoundSql boundSql = boundSql("batchInsert", namedListParam(entity));

        assertEquals(12, boundSql.getParameterMappings().size());
        assertNull("检查项目名缺失时应写成 NULL", boundSql.getAdditionalParameter("__frch_item_0.examItemName"));
        assertEquals("A类", boundSql.getAdditionalParameter("__frch_item_0.abnormalType"));
    }

    @Test
    public void batchUpdateShouldAssignAbnormalTypeWhenPresent() {
        VocaPatientDangerValue entity = new VocaPatientDangerValue();
        entity.setIdVocaPatientDangerValue(99L);
        entity.setAbnormalType("B类");

        String sql = normalize(boundSql("batchUpdate", namedListParam(entity)).getSql());

        assertTrue(sql, sql.contains("abnormalType = ?"));
        assertTrue(sql, sql.contains("where idVocaPatientDangerValue = ?"));
    }

    @Test
    public void batchUpdateShouldNotTouchAbnormalTypeWhenNull() {
        VocaPatientDangerValue entity = new VocaPatientDangerValue();
        entity.setIdVocaPatientDangerValue(99L);
        entity.setDepartName("CT室");

        String sql = normalize(boundSql("batchUpdate", namedListParam(entity)).getSql());

        assertFalse("不能把未传的 abnormalType 覆盖成 NULL", sql.contains("abnormalType"));
    }

    @Test
    public void updateSingleShouldAssignAbnormalTypeAndExamItemNameWhenPresent() {
        VocaPatientDangerValue entity = new VocaPatientDangerValue();
        entity.setIdVocaPatientDangerValue(99L);
        entity.setAbnormalType("B类");
        entity.setExamItemName("胸部CT低剂量平扫+三维成像");

        String sql = normalize(boundSql("updateSingle", entity).getSql());

        assertTrue(sql, sql.contains("abnormalType = ?"));
        assertTrue(sql, sql.contains("examItemName = ?"));
        assertTrue(sql, sql.contains("where idVocaPatientDangerValue = ?"));
    }

    @Test
    public void updateSingleShouldNotTouchUnsetColumns() {
        VocaPatientDangerValue entity = new VocaPatientDangerValue();
        entity.setIdVocaPatientDangerValue(99L);
        entity.setDepartName("CT室");

        String sql = normalize(boundSql("updateSingle", entity).getSql());

        assertFalse("不能把未传的 abnormalType 覆盖成 NULL", sql.contains("abnormalType"));
        assertFalse("不能把未传的 examItemName 覆盖成 NULL", sql.contains("examItemName"));
    }

    /**
     * 与 Mapper 接口一致：batchInsert/batchUpdate 的入参是 @Param("list")，
     * MyBatis 运行时拿到的是 ParamMap，XML 里的 collection="list" 依赖这个 key。
     */
    private Map<String, List<VocaPatientDangerValue>> namedListParam(VocaPatientDangerValue entity) {
        return Collections.singletonMap("list", Collections.singletonList(entity));
    }

    private BoundSql boundSql(String statementId, Object parameter) {
        MappedStatement statement = configuration.getMappedStatement(NAMESPACE + "." + statementId);
        return statement.getBoundSql(parameter);
    }

    private List<String> parameterProperties(BoundSql boundSql) {
        List<String> properties = new ArrayList<>();
        boundSql.getParameterMappings().forEach(mapping -> properties.add(mapping.getProperty()));
        return properties;
    }

    private String normalize(String sql) {
        return sql.replaceAll("\\s+", " ").trim();
    }
}
