package com.hjk.init.hems.hemsinterface.service.common;

import com.hjk.init.hems.hemsinterface.task.common.ConclusionSevereLevelSyncTask;
import com.hjk.init.hems.hemsinterface.task.common.ReportSyncTask;
import com.hjk.init.hems.hemsinterface.task.common.UpdateQuestionnaireTask;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit4.SpringRunner;

import javax.annotation.Resource;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * 职业病联调 profile（{@code ocdtest}）冒烟测试。
 *
 * <p>验证：profile 能正常启动 Spring 上下文、两个数据源都能连上、关键配置生效
 * （occupational.enabled=true、hospital.thirdIdColumn=archivesCode）。</p>
 *
 * <p>类名以 IT 结尾，默认 {@code mvn test} 不执行，需要显式指定：
 * {@code mvn -o test -Dtest=OccupationalProfileSmokeIT -DfailIfNoSpecifiedTests=false}</p>
 *
 * @author zlp
 * @since 2026-09-22
 */
@RunWith(SpringRunner.class)
@SpringBootTest
@ActiveProfiles("ocdtest")
public class OccupationalProfileSmokeIT {

    /** 禁用定时任务，避免冒烟测试期间自动跑同步任务往联调库写数据 */
    @MockBean(name = "reportSyncTask")
    private ReportSyncTask reportSyncTask;
    @MockBean(name = "commonConclusionSevereLevelSyncTask")
    private ConclusionSevereLevelSyncTask conclusionSevereLevelSyncTask;
    @MockBean(name = "updateQuestionnaireTask")
    private UpdateQuestionnaireTask updateQuestionnaireTask;

    @Resource(name = "trDatasource")
    private DataSource trDataSource;
    @Resource(name = "wjDatasource")
    private DataSource wjDataSource;

    @Value("${occupational.enabled:false}")
    private boolean occupationalEnabled;

    @Value("${hospital.thirdIdColumn:}")
    private String thirdIdColumn;

    @Test
    public void ocdtest_profile应能启动并连上主检库与体软库() throws SQLException {
        assertTrue("ocdtest profile 应打开职业病开关 occupational.enabled", occupationalEnabled);
        assertEquals("hospital.thirdIdColumn 应为 archivesCode", "archivesCode", thirdIdColumn);

        try (Connection c = trDataSource.getConnection()) {
            assertEquals("主检库应为 hlzj_ningxiayikeda", "hlzj_ningxiayikeda", queryString(c, "select database()"));
            // 职业病字典表已由 hlzj 侧建好
            assertTrue("主检库应存在 ocd_dict_factor 表", count(c, "select count(*) from ocd_dict_factor") >= 0);
            assertTrue("主检库应存在 DictFeeItem 表", count(c, "select count(*) from DictFeeItem") > 0);
        }

        try (Connection c = wjDataSource.getConnection()) {
            assertEquals("体软库应为 hems-sudaer", "hems-sudaer", queryString(c, "select db_name()"));
            assertTrue("体软库应存在 ocd_dict_factor 表", count(c, "select count(*) from ocd_dict_factor") > 0);
            assertTrue("体软库应存在 VocaPatientElectricalAudiometry 表",
                    count(c, "select count(*) from VocaPatientElectricalAudiometry") > 0);
        }
    }

    private String queryString(Connection c, String sql) throws SQLException {
        try (Statement s = c.createStatement(); ResultSet r = s.executeQuery(sql)) {
            return r.next() ? r.getString(1) : null;
        }
    }

    private int count(Connection c, String sql) throws SQLException {
        try (Statement s = c.createStatement(); ResultSet r = s.executeQuery(sql)) {
            r.next();
            return r.getInt(1);
        }
    }
}
