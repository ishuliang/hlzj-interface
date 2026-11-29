package com.hjk.init.hems.hemsinterface.mapper.tr;

import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatient;
import org.apache.ibatis.datasource.unpooled.UnpooledDataSource;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.junit.Test;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;
import static org.junit.Assert.*;

public class MianyangPendingStatusMapperTest {
    @Test
    public void onlyPendingRowsCanChangeAndOnlyStateColumnIsWritten() throws Exception {
        Configuration config = new Configuration(new Environment("test", new JdbcTransactionFactory(),
                new UnpooledDataSource("org.h2.Driver", "jdbc:h2:mem:mianyang;MODE=MySQL", "sa", "")));
        config.addMapper(MianyangPendingStatusMapper.class);
        try (SqlSession session = new SqlSessionFactoryBuilder().build(config).openSession(true)) {
            Statement stmt = session.getConnection().createStatement();
            stmt.execute("CREATE TABLE VocaPatient (ID_Patient INT PRIMARY KEY,PatientCode VARCHAR(50),patientThirdCode VARCHAR(50),"
                    + "IS_State VARCHAR(5),Deleted INT,isRunning INT,canPushReport INT,conclusion VARCHAR(50),OperateTime VARCHAR(50))");
            stmt.execute("INSERT INTO VocaPatient VALUES (1,'LOCAL','P1','5',0,0,0,'保留结论','原时间'),"
                    + "(2,'P2',NULL,'3',0,0,0,'结论','时间'),(3,'VTEST','','5',0,0,0,'结论','时间'),"
                    + "(4,'P4','','6',0,0,0,'结论','时间'),(5,'P5','','5',1,0,0,'结论','时间'),"
                    + "(6,'P6','','5',0,1,0,'结论','时间'),(7,'P7','','5',0,0,1,'结论','时间')");
            MianyangPendingStatusMapper mapper = session.getMapper(MianyangPendingStatusMapper.class);
            assertEquals(7, mapper.upperBound());
            assertEquals(5, mapper.countPending(7));
            List<VocaPatient> rows = mapper.page(0, 7);
            assertEquals(5, rows.size());
            assertEquals("P1", rows.get(0).getPatientCode());
            assertEquals(0, mapper.advance(1, "3", "6")); // 旧状态已改变
            assertEquals(0, mapper.advance(1, "5", "4"));
            assertEquals(1, mapper.advance(1, "5", "9"));
            for (int id = 3; id <= 7; id++) assertEquals(0, mapper.advance(id, "5", "8"));
            ResultSet rs = stmt.executeQuery("SELECT * FROM VocaPatient WHERE ID_Patient=1"); rs.next();
            assertEquals("9", rs.getString("IS_State"));
            assertEquals("保留结论", rs.getString("conclusion"));
            assertEquals("原时间", rs.getString("OperateTime"));
            assertEquals(0, rs.getInt("canPushReport"));
            assertEquals(1, mapper.page(6, 7).size());
            // 新增6、7进入同步范围，8、9排除；旧状态匹配也不能回退或重复更新。
            stmt.execute("INSERT INTO VocaPatient VALUES (8,'P8','','7',0,0,0,'保留','时间'),"
                    + "(9,'P9','','8',0,0,0,'保留','时间'),(10,'P10','','9',0,0,0,'保留','时间')");
            assertEquals(8, mapper.upperBound());
            assertEquals(1, mapper.page(7, 10).size());
            assertEquals(8, mapper.page(7, 10).get(0).getIdPatient().intValue());
            assertEquals(0, mapper.advance(8, "7", "6"));
            assertEquals(0, mapper.advance(8, "7", "7"));
            assertEquals(1, mapper.advance(8, "7", "8"));
            assertEquals(0, mapper.advance(8, "7", "9"));
            assertEquals(0, mapper.advance(9, "8", "9"));
            assertEquals(0, mapper.advance(10, "9", "9"));
            assertEquals(1, mapper.advance(4, "6", "7"));
        }
    }
}
