package com.hjk.init.hems.hemsinterface.mapper.wj.mianyang;

import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.session.Configuration;
import org.junit.Test;

import java.io.InputStream;
import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;

public class QualityCrisisMapperTest {
    @Test
    public void bindsPatientAndSupplementsOnlyUncoveredWarningRoots() throws Exception {
        Configuration configuration = new Configuration();
        String resource = "mapper/wj/mianyang/QualityCrisisMapper.xml";
        try (InputStream input = Resources.getResourceAsStream(resource)) {
            new XMLMapperBuilder(input, configuration, resource, configuration.getSqlFragments()).parse();
        }
        MappedStatement statement = configuration.getMappedStatement(
                QualityCrisisMapper.class.getName() + ".selectByPatientId");
        BoundSql bound = statement.getBoundSql(Collections.singletonMap("idPatient", 99));
        String sql = bound.getSql().replaceAll("\\s+", " ");
        assertThat(sql).contains("from VocaQualityCheckDetail q")
                .contains("w.ID_Warning = coalesce(nullif(q.ID_Warning, 0), r.ID_Warning)")
                .contains("w.ID_Patient = q.ID_Patient")
                .contains("where q.ID_Patient = ?")
                .contains("w.FollowState <> N'删除'")
                .contains("q.ExamItemResultsText as abnormalWarning")
                .contains("coalesce(w.NoticeWarningId, 0) = 0")
                .contains("coalesce(w.ParentWarningId, 0) = 0")
                .contains("row_number() over")
                .contains("where w.rootOrder = 1")
                .contains("select 1 from qualityRecords q")
                .doesNotContain("distinct", "group by");
        assertThat(bound.getParameterMappings()).hasSize(2);
        assertThat(bound.getParameterMappings()).allMatch(p -> "idPatient".equals(p.getProperty()));
    }
}
