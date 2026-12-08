package com.hjk.init.hems.hemsinterface.mapper.wj.common;

import com.hjk.init.hems.hemsinterface.domain.dto.MianyangSourceStatus;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.datasource.unpooled.UnpooledDataSource;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.junit.Test;
import java.sql.Statement;
import java.util.Arrays;
import java.util.List;
import static org.junit.Assert.*;

public class MianyangPendingStatusSourceMapperTest {
    @Test
    public void onlyReadsRequestedNonDeletedStatusesWithFiveSecondStatementTimeout() throws Exception {
        Configuration config = new Configuration(new Environment("test", new JdbcTransactionFactory(),
                new UnpooledDataSource("org.h2.Driver", "jdbc:h2:mem:mianyang_source;MODE=MSSQLServer", "sa", "")));
        config.addMapper(MianyangPendingStatusSourceMapper.class);
        try (SqlSession session = new SqlSessionFactoryBuilder().build(config).openSession(true)) {
            Statement stmt = session.getConnection().createStatement();
            stmt.execute("CREATE TABLE VocaPatient (PatientCode VARCHAR(50), IS_State VARCHAR(5), Deleted INT)");
            stmt.execute("INSERT INTO VocaPatient VALUES ('P1','6',0),('P2','9',NULL),('P3','8',1),('P4','4',0)");
            List<MianyangSourceStatus> result = session.getMapper(MianyangPendingStatusSourceMapper.class)
                    .query(Arrays.asList("P1", "P2", "P3"));
            assertEquals(2, result.size());
            assertEquals("P1", result.get(0).getPatientCode());
            assertEquals("6", result.get(0).getState());
            assertEquals("9", result.get(1).getState());
            assertEquals(5, MianyangPendingStatusSourceMapper.class.getMethod("query", List.class)
                    .getAnnotation(Options.class).timeout());
        }
    }
}
