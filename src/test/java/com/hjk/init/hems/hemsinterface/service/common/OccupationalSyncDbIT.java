package com.hjk.init.hems.hemsinterface.service.common;

import com.hjk.init.hems.hemsinterface.domain.tr.CalendarDataSyncRecord;
import com.hjk.init.hems.hemsinterface.service.SysConfigService;
import com.hjk.init.hems.hemsinterface.task.common.ConclusionSevereLevelSyncTask;
import lombok.extern.slf4j.Slf4j;
import com.hjk.init.hems.hemsinterface.task.common.ReportSyncTask;
import com.hjk.init.hems.hemsinterface.task.common.UpdateQuestionnaireTask;
import org.junit.Assume;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit4.SpringRunner;

import javax.annotation.Resource;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 职业健康（F08）数据同步 —— 真实双库联调验证（opt-in，类名以 IT 结尾，默认 mvn test 不执行）。
 *
 * <p>验证内容：
 * <ol>
 *     <li>字典同步：7 张 ocd_dict_* 表按体软主键全量镜像（源主键集合 == 目标主键集合）；
 *         sys_code_type 只做 upsert（目标可多于源）；</li>
 *     <li>体检人职业检数据：人员职业资料、电测听点位与汇总逐值镜像；重复同步幂等（点位数不增加）；
 *         写入独立的 ThirdOcdMd5；<b>不触碰</b> VocaPatientOcdConclusion / VocaPatientConclusionOcdFeeItem。</li>
 * </ol>
 * </p>
 *
 * <p><b>运行方式</b>（会真实写目标测试库，请只对测试库执行）：
 * <pre>
 * mvn -o test -Dtest=OccupationalSyncDbIT -DfailIfNoSpecifiedTests=false \
 *   -Docd.test.tr.password=xxx -Docd.test.wj.password=xxx \
 *   -Docd.test.tr.url='jdbc:mysql://10.20.4.98:2881/hlzj_test?useSSL=false&amp;serverTimezone=GMT%2B8&amp;allowPublicKeyRetrieval=true' \
 *   -Docd.test.wj.url='jdbc:sqlserver://10.20.200.235:1433;DatabaseName=hems-sudaer;encrypt=false' \
 *   -Docd.test.patientCodes=102406240003,102408280001
 * </pre>
 * 口令不写进代码，必须通过系统属性传入。</p>
 *
 * @author zlp
 * @since 2026-09-22
 */
@RunWith(SpringRunner.class)
@SpringBootTest(properties = {
        // 被测开关
        "occupational.enabled=${ocd.test.enabled:true}",
        // 体软三方患者ID列（分科同步的 examData 查询会拼该列）；test profile 未配置时默认 hisPatientId，
        // 而 hems-sudaer 用的是 ArchivesCode，不覆盖会导致 Invalid column name 'hisPatientId'
        "hospital.thirdIdColumn=${ocd.test.thirdIdColumn:archivesCode}",
        // 目标库（智能主检测试库）
        "spring.datasource.tr.url=${ocd.test.tr.url:jdbc:mysql://10.20.4.98:2881/hlzj_test?useSSL=false&serverTimezone=GMT%2B8&allowPublicKeyRetrieval=true}",
        "spring.datasource.tr.username=${ocd.test.tr.username:root@sys}",
        "spring.datasource.tr.password=${ocd.test.tr.password:}",
        // 体软源库
        "spring.datasource.wj.url=${ocd.test.wj.url:jdbc:sqlserver://10.20.200.235:1433;DatabaseName=hems-sudaer;encrypt=false}",
        "spring.datasource.wj.username=${ocd.test.wj.username:sa}",
        "spring.datasource.wj.password=${ocd.test.wj.password:}"
})
@ActiveProfiles("test")
@Slf4j
public class OccupationalSyncDbIT {

    /**
     * 禁用定时任务：本用例只验证职业健康同步链路，避免每分钟/每小时的分科、结论等级等任务
     * 同时对测试库产生大量写入，干扰断言。
     */
    @MockBean(name = "reportSyncTask")
    private ReportSyncTask reportSyncTask;
    @MockBean(name = "commonConclusionSevereLevelSyncTask")
    private ConclusionSevereLevelSyncTask conclusionSevereLevelSyncTask;
    @MockBean(name = "updateQuestionnaireTask")
    private UpdateQuestionnaireTask updateQuestionnaireTask;
    /**
     * SysConfigService#getConfigValue 内部走 Redis 缓存；本联调环境 Redis 不可达时，
     * 新建字典检查项的分支会因此抛异常、导致检查项字典与业务检查项写入中断。
     * 这里 mock 掉（getConfigValue 返回 null 时代码走内置默认模板），让用例只验证同步逻辑。
     */
    @MockBean
    private SysConfigService sysConfigService;

    @Resource(name = "trDatasource")
    private DataSource trDataSource;
    @Resource(name = "wjDatasource")
    private DataSource wjDataSource;

    @Resource(name = "commonOccupationalDictionarySync")
    private OccupationalDictionarySyncService dictionarySyncService;
    @Resource(name = "commonOccupationalPatientSync")
    private OccupationalPatientSyncService patientSyncService;
    @Resource(name = "commonPatientExamResultDataEntry")
    private PatientExamResultDataEntry patientExamResultDataEntry;

    private static String sys(String key, String defaultValue) {
        String value = System.getProperty(key);
        return value == null || value.isEmpty() ? defaultValue : value;
    }

    /**
     * 按指定体检号做分科数据同步（含职业检数据），用于联调时按号补数据。
     *
     * <p>入参通过 {@code -Docd.test.deptSyncPatientCodes=} 提供，逗号分隔；既支持体软体检号
     * （PatientCode），也支持体软人员主键（ID_Patient，会自动解析成体检号）。</p>
     *
     * <p>两步：① 目标库若还没有该体检单，先按体软数据完整导入（建单 + 分科数据，等价于
     * TestController 的 /common/test/syncExamDataList）；② 再走主检页手动同步同一路径
     * （updateDepartAndFeeAndItemInfos），刷新分科数据并触发职业检数据（职业资料 + 电测听）同步。</p>
     */
    @Test
    public void 指定体检号的分科数据同步() throws Exception {
        assumePasswordProvided();
        String raw = sys("ocd.test.deptSyncPatientCodes", "");
        Assume.assumeTrue("未提供 -Docd.test.deptSyncPatientCodes，跳过分科数据同步用例", !raw.trim().isEmpty());

        List<String> patientCodes = resolveToPatientCodes(raw);
        Assume.assumeFalse("入参在体软库都查不到对应体检号，跳过", patientCodes.isEmpty());
        log.info("开始分科数据同步，体检号={}", patientCodes);

        long start = System.currentTimeMillis();
        for (String patientCode : patientCodes) {
            // ① 目标库可能还没这张体检单，先完整导入（建单 + 分科数据）
            try {
                patientExamResultDataEntry.testPullReport(Collections.singletonList(patientCode));
            } catch (Exception e) {
                log.error("体检号[{}]完整导入失败，跳过", patientCode, e);
            }
        }
        for (String patientCode : patientCodes) {
            // ② 手动同步路径：刷新分科数据 + 触发职业检数据同步
            try {
                patientExamResultDataEntry.updateDepartAndFeeAndItemInfos(Collections.singletonList(patientCode));
            } catch (Exception e) {
                log.error("体检号[{}]分科/职业检数据同步失败", patientCode, e);
            }
        }
        log.info("分科数据同步执行完成，体检号={}，耗时={}ms", patientCodes, System.currentTimeMillis() - start);
    }

    /**
     * 按历年数据同步路径（{@code executeHistoryData}，即 CalendarTask → pullHistoryReport 走的链路）
     * 做分科 + 职业检数据同步，用于验证/补某一天的历史数据。
     *
     * <p>参数：{@code -Docd.test.historyDate=yyyyMMdd}（必填）、{@code -Docd.test.historyState=6}。</p>
     */
    @Test
    public void 按历年数据同步路径的分科数据同步() throws Exception {
        assumePasswordProvided();
        String date = sys("ocd.test.historyDate", "");
        Assume.assumeTrue("未提供 -Docd.test.historyDate，跳过历年数据同步用例", !date.trim().isEmpty());

        Integer state = Integer.valueOf(sys("ocd.test.historyState", "6"));
        CalendarDataSyncRecord record = new CalendarDataSyncRecord();
        record.setFinalExamDate(date.trim());

        long start = System.currentTimeMillis();
        patientExamResultDataEntry.executeHistoryData(state, record, 0);
        log.info("历年数据同步执行完成：date={}，state={}，syncedReportNum={}，failCodes={}，耗时={}ms",
                date, state, record.getSyncedReportNum(), record.getFailPatientCodes(), System.currentTimeMillis() - start);
    }

    /**
     * 按时间范围做分科数据同步（走 {@code execute(state, isFilterByPatientCode, startDate, offsetDays)} 路径，
     * 该路径已带职业检数据同步），用于补历史窗口外的数据。
     *
     * <p>参数：{@code -Docd.test.syncFromDate=yyyy-MM-dd}（必填，作为窗口结束日）、
     * {@code -Docd.test.syncOffsetDays=0}（窗口起始日 = 结束日 + offsetDays）、
     * {@code -Docd.test.syncState=4}。</p>
     */
    @Test
    public void 按时间范围的分科数据同步() throws Exception {
        assumePasswordProvided();
        String from = sys("ocd.test.syncFromDate", "");
        Assume.assumeTrue("未提供 -Docd.test.syncFromDate，跳过按时间范围同步用例", !from.trim().isEmpty());

        Integer state = Integer.valueOf(sys("ocd.test.syncState", "4"));
        Integer offsetDays = Integer.valueOf(sys("ocd.test.syncOffsetDays", "0"));
        Date fromDate = new SimpleDateFormat("yyyy-MM-dd").parse(from.trim());

        long start = System.currentTimeMillis();
        patientExamResultDataEntry.execute(state, false, fromDate, offsetDays);
        log.info("按时间范围同步执行完成：state={}，窗口结束日={}，offsetDays={}，耗时={}ms",
                state, from, offsetDays, System.currentTimeMillis() - start);
    }

    /**
     * 把入参解析成体软体检号（PatientCode）：先按 PatientCode 直查，查不到再按体软人员主键 ID_Patient 解析。
     */
    private List<String> resolveToPatientCodes(String raw) throws SQLException {
        List<String> codes = new ArrayList<>();
        for (String item : raw.split(",")) {
            String value = item.trim();
            if (value.isEmpty()) {
                continue;
            }
            String code = queryString(wjDataSource, "select top 1 PatientCode from VocaPatient where PatientCode = ?", value);
            if (code == null) {
                code = queryString(wjDataSource, "select top 1 PatientCode from VocaPatient where ID_Patient = ?", value);
            }
            if (code == null) {
                log.warn("入参[{}]在体软库查不到 PatientCode / ID_Patient，跳过", value);
                continue;
            }
            log.info("入参[{}] 解析为体软体检号[{}]", value, code.trim());
            codes.add(code.trim());
        }
        return codes;
    }

    /**
     * 字典同步：7 张 ocd_dict_* 表目标库与体软源库主键集合完全一致；sys_code_type 按稳定编码匹配、
     * 同步后不出现重复编码（两个库的 sys_code_type_id 会重新编号，不能按主键匹配）。
     */
    @Test
    public void 字典同步应把体软职业健康字典镜像到目标库() throws Exception {
        assumePasswordProvided();
        int beforeFactor = count(trDataSource, "select count(*) from ocd_dict_factor");
        log.info("字典同步前目标库 ocd_dict_factor 行数={}（全新目标库为 0 属正常）", beforeFactor);

        dictionarySyncService.execute();

        assertPkMirrored("ocd_dict_factor_type", "factor_type_id", null);
        assertPkMirrored("ocd_dict_factor", "factor_id", null);
        assertPkMirrored("ocd_dict_factor_status", "factor_status_id", null);
        assertPkMirrored("ocd_dict_conclusion_type", "concolusion_type_id", null);
        assertPkMirrored("ocd_dict_disease_type", "id_disease_type", null);
        // 结论目录：体软存在个别 briefcode 超出目标列宽的数据，这类行无法写入但必须留下定位日志
        assertMirroredExceptOverflow("ocd_dict_conclusion", "conclusion_id", "briefcode");

        // sys_code_type：按稳定编码匹配（主键会重新编号），目标库应包含体软全部编码且无重复
        String scope = "(parent_type_code in ('physical:types','position:status','radiateEvaluation')"
                + " or type_code = 'radiateEvaluation')";
        Set<String> sourceCodes = codeSet(wjDataSource, scope);
        Set<String> targetCodes = codeSet(trDataSource, scope);
        assertTrue("sys_code_type 目标库应包含体软全部编码（允许存在目标侧扩展记录）",
                targetCodes.containsAll(sourceCodes));
        // 同步不得为「体软来源的编码」产生重复行（这是按不稳定主键 upsert 会踩的坑）；
        // 目标侧历史遗留的、非体软来源的重复编码不属于本功能范围，只告警不失败。
        int duplicatedForSourceCodes = duplicatedCodesAmong(trDataSource, sourceCodes, scope);
        assertEquals("同步不得为体软来源的编码产生重复行（按体软主键 upsert 会导致重复）", 0, duplicatedForSourceCodes);
        int duplicatedAll = count(trDataSource,
                "select count(*) from (select type_code, parent_type_code, count(*) c from sys_code_type where "
                        + scope + " group by type_code, parent_type_code having c > 1) t");
        if (duplicatedAll > 0) {
            log.warn("目标库 sys_code_type 存在 {} 个重复编码（非体软来源，属目标侧历史数据问题，本功能不做删除）",
                    duplicatedAll);
        }

        // 编码重编号的典型样本：目标库同编码行的名称应与体软一致
        assertSysCodeTypeMirrored("physical:types:L");
        assertSysCodeTypeMirrored("physical:types:Y");
        assertSysCodeTypeMirrored("position:status:B");

        // 收费项关系表：id_fee_item 必须是「主检收费项 id」，且指向的收费项名称与体软一致
        assertFeeItemRelationMappedToTargetFeeItems();

        // 抽查一条危害因素的关键字段是否真正同步到位
        assertFieldMirrored("ocd_dict_factor", "factor_id", "factor_name");
        assertFieldMirrored("ocd_dict_conclusion", "conclusion_id", "conclusion_name");
    }

    /**
     * 体检人职业检数据：职业资料、电测听点位与汇总逐值镜像；重复同步幂等；不触碰目标结论表。
     */
    @Test
    public void 体检人职业检数据应镜像源库且重复同步幂等() throws Exception {
        assumePasswordProvided();
        List<String> patientCodes = Arrays.asList(
                sys("ocd.test.patientCodes", "102406240003,102408280001").split(","));
        assertFalse("必须提供至少一个两边都存在的体检号", patientCodes.isEmpty());
        long matched = 0;
        for (String patientCode : patientCodes) {
            if (existsPatient(patientCode)) {
                matched++;
            }
        }
        Assume.assumeTrue("目标库中不存在配置的体检号（" + patientCodes + "），跳过体检人职业检数据用例", matched > 0);

        int conclusionBefore = count(trDataSource, "select count(*) from VocaPatientOcdConclusion");
        int feeItemBefore = count(trDataSource, "select count(*) from VocaPatientConclusionOcdFeeItem");

        patientSyncService.syncByPatientCodes(patientCodes);

        for (String patientCode : patientCodes) {
            Integer idPatient = queryInt(trDataSource,
                    "select ID_Patient from VocaPatient where patientThirdCode = ?", patientCode);
            assertNotNull("目标库应存在体检号 " + patientCode + " 的体检单", idPatient);

            // 1. 独立 MD5 与复查标识已写入
            String md5 = queryString(trDataSource,
                    "select ThirdOcdMd5 from VocaPatient where ID_Patient = ?", idPatient);
            assertNotNull("ThirdOcdMd5 应已写入（体检号 " + patientCode + "）", md5);
            assertFalse("ThirdOcdMd5 不应为空串", md5.trim().isEmpty());

            // 2. 人员职业资料逐值比对
            assertEquals("PhysicalTypes 应与体软一致",
                    sourceExtend(patientCode, "PhysicalTypes"), targetExtend(idPatient, "PhysicalTypes"));
            assertEquals("PositionStatus 应与体软一致",
                    sourceExtend(patientCode, "PositionStatus"), targetExtend(idPatient, "PositionStatus"));
            assertEquals("OcdFactorId 应与体软一致",
                    sourceExtend(patientCode, "OcdFactorId"), targetExtend(idPatient, "OcdFactorId"));
            assertEquals("OcdFactorName 应与体软一致",
                    sourceExtend(patientCode, "OcdFactorName"), targetExtend(idPatient, "OcdFactorName"));
            assertEquals("OcdFactorType 应与体软一致",
                    sourceExtend(patientCode, "OcdFactorType"), targetExtend(idPatient, "OcdFactorType"));

            // 3. 电测听点位逐值比对（忽略行顺序）
            List<String> sourcePoints = sourceAudiometryPoints(patientCode);
            List<String> targetPoints = targetAudiometryPoints(idPatient);
            assertEquals("电测听点位数应与体软一致（体检号 " + patientCode + "）", sourcePoints, targetPoints);

            // 4. 电测听汇总比对
            assertEquals("电测听汇总 left_avg_bone 应一致",
                    sourceExtendValue(patientCode, "left_avg_bone"), targetExtendValue(idPatient, "left_avg_bone"));
            assertEquals("电测听汇总 rightCondMtmv 应一致",
                    sourceExtendValue(patientCode, "rightCondMtmv"), targetExtendValue(idPatient, "rightCondMtmv"));

            // 5. 幂等：再同步一次，点位数不增加
            patientSyncService.syncByPatientCodes(Collections.singletonList(patientCode));
            assertEquals("重复同步不应产生重复点位",
                    sourcePoints.size(), targetAudiometryPoints(idPatient).size());
            assertEquals("重复同步不应产生重复汇总行",
                    1, count(trDataSource, "select count(*) from ElecAudioMetryExtend where id_patient = ?", idPatient));
        }

        // 6. 边界：不得写目标侧维护的职业结论表
        assertEquals("不得写入 VocaPatientOcdConclusion", conclusionBefore,
                count(trDataSource, "select count(*) from VocaPatientOcdConclusion"));
        assertEquals("不得写入 VocaPatientConclusionOcdFeeItem", feeItemBefore,
                count(trDataSource, "select count(*) from VocaPatientConclusionOcdFeeItem"));
    }

    /* ============================ 断言辅助 ============================ */

    private Set<String> codeSet(DataSource ds, String scope) throws SQLException {
        Set<String> codes = new LinkedHashSet<>();
        try (Connection c = ds.getConnection(); Statement s = c.createStatement();
             ResultSet r = s.executeQuery("select type_code from sys_code_type where " + scope + " order by type_code")) {
            while (r.next()) {
                codes.add(r.getString(1));
            }
        }
        return codes;
    }

    private void assertSysCodeTypeMirrored(String typeCode) throws SQLException {
        String sql = "select type_name from sys_code_type where type_code = ?";
        assertEquals("sys_code_type[" + typeCode + "] 名称应同步一致",
                queryString(wjDataSource, sql, typeCode), queryString(trDataSource, sql, typeCode));
    }


    /**
     * 收费项关系表校验（F08-I01 收费项映射）：
     * <ol>
     *     <li>目标库 {@code id_fee_item} 必须都能关联到主检 DictFeeItem（不能把体软收费项 id 直接落库）；</li>
     *     <li>关联到的主检收费项名称必须与体软收费项名称一致（证明是「按名称」映射正确的）；</li>
     *     <li>除「体软字典里查不到名称」的行外，源关系行必须全部落库。</li>
     * </ol>
     */
    private void assertFeeItemRelationMappedToTargetFeeItems() throws SQLException {
        Map<Integer, Integer> sourceRelations = relationRows(wjDataSource);
        Map<Integer, String> sourceFeeItemNames = feeItemNames(wjDataSource);
        Map<Integer, Integer> targetRelations = relationRows(trDataSource);
        Map<Integer, String> targetFeeItemNames = feeItemNames(trDataSource);

        int orphanRefs = 0;
        int nameMismatch = 0;
        int checked = 0;
        for (Map.Entry<Integer, Integer> entry : targetRelations.entrySet()) {
            String targetName = targetFeeItemNames.get(entry.getValue());
            if (targetName == null) {
                orphanRefs++;
                continue;
            }
            Integer sourceFeeItemId = sourceRelations.get(entry.getKey());
            String sourceName = sourceFeeItemId == null ? null : sourceFeeItemNames.get(sourceFeeItemId);
            if (sourceName == null) {
                continue;
            }
            checked++;
            if (!sourceName.trim().equals(targetName.trim())) {
                nameMismatch++;
                if (nameMismatch <= 5) {
                    log.error("关系行[{}]收费项名称不一致：体软=[{}] 主检=[{}]", entry.getKey(), sourceName, targetName);
                }
            }
        }
        assertEquals("目标关系表的 id_fee_item 必须都能关联到主检收费项（不得直接落库体软收费项 id）", 0, orphanRefs);
        assertEquals("按名称映射后，主检收费项名称必须与体软收费项名称一致", 0, nameMismatch);
        assertTrue("应至少校验到一条关系行的收费项名称", checked > 0);

        // 除体软字典缺名称的行外，源关系行必须全部落库
        Set<Integer> expected = new LinkedHashSet<>();
        for (Map.Entry<Integer, Integer> entry : sourceRelations.entrySet()) {
            String sourceName = sourceFeeItemNames.get(entry.getValue());
            if (sourceName != null && !sourceName.trim().isEmpty()) {
                expected.add(entry.getKey());
            }
        }
        assertEquals("除体软字典缺名称的行外，收费项关系行应全部落库", expected, targetRelations.keySet());
        log.info("收费项关系表校验通过：已落库={}，源关系行={}，体软字典缺名称未落库={}",
                targetRelations.size(), sourceRelations.size(), sourceRelations.size() - expected.size());
    }

    private Map<Integer, Integer> relationRows(DataSource ds) throws SQLException {
        Map<Integer, Integer> rows = new LinkedHashMap<>();
        try (Connection c = ds.getConnection(); Statement s = c.createStatement();
             ResultSet r = s.executeQuery("select factor_status_fee_item_id, id_fee_item from ocd_dict_factor_status_fee_item")) {
            while (r.next()) {
                rows.put(r.getInt(1), r.getInt(2));
            }
        }
        return rows;
    }

    private Map<Integer, String> feeItemNames(DataSource ds) throws SQLException {
        Map<Integer, String> names = new LinkedHashMap<>();
        try (Connection c = ds.getConnection(); Statement s = c.createStatement();
             ResultSet r = s.executeQuery("select ID_FeeItem, FeeItemName from DictFeeItem")) {
            while (r.next()) {
                names.put(r.getInt(1), r.getString(2));
            }
        }
        return names;
    }

    private void assertPkMirrored(String table, String pk, String extraWhere) throws SQLException {
        Set<Integer> source = pkSet(wjDataSource, table, pk, extraWhere);
        Set<Integer> target = pkSet(trDataSource, table, pk, extraWhere);
        assertFalse(table + " 体软源库不应为空（用例前提）", source.isEmpty());
        assertEquals(table + " 主键集合应与体软源库完全一致（含孤儿清理）", source, target);
    }

    /**
     * 体软存在超过目标列宽的数据时：除这些行外目标库应与源库一致，
     * 且这些行必须缺失（被跳过并记录 ERROR 日志），不得写入被截断/错误的中间值。
     */
    private void assertMirroredExceptOverflow(String table, String pk, String column) throws SQLException {
        int targetWidth = columnWidth(trDataSource, table, column);
        Set<Integer> overflow = overflowIds(wjDataSource, table, pk, column, targetWidth);
        Set<Integer> source = pkSet(wjDataSource, table, pk, null);
        Set<Integer> target = pkSet(trDataSource, table, pk, null);
        Set<Integer> expected = new LinkedHashSet<>(source);
        expected.removeAll(overflow);
        assertEquals(table + " 除超宽行外主键集合应与体软一致", expected, target);
        if (!overflow.isEmpty()) {
            log.warn("{}.{} 有 {} 行超出目标列宽({})，已按文档要求跳过并记录 ERROR 日志，主键={}",
                    table, column, overflow.size(), targetWidth, overflow);
        }
    }

    private int columnWidth(DataSource ds, String table, String column) throws SQLException {
        String sql = "select character_maximum_length from information_schema.columns "
                + "where table_schema = database() and lower(table_name) = '" + table.toLowerCase()
                + "' and lower(column_name) = '" + column.toLowerCase() + "'";
        try (Connection c = ds.getConnection(); Statement s = c.createStatement(); ResultSet r = s.executeQuery(sql)) {
            return r.next() ? r.getInt(1) : -1;
        }
    }

    private Set<Integer> overflowIds(DataSource ds, String table, String pk, String column, int maxWidth) throws SQLException {
        Set<Integer> ids = new LinkedHashSet<>();
        try (Connection c = ds.getConnection(); Statement s = c.createStatement();
             ResultSet r = s.executeQuery("select " + pk + " from " + table + " where len(" + column + ") > " + maxWidth)) {
            while (r.next()) {
                ids.add(r.getInt(1));
            }
        }
        return ids;
    }

    private void assertFieldMirrored(String table, String pk, String field) throws SQLException {
        Integer id = pkSet(wjDataSource, table, pk, null).iterator().next();
        String sourceValue = queryString(wjDataSource, "select " + field + " from " + table + " where " + pk + " = ?", id);
        String targetValue = queryString(trDataSource, "select " + field + " from " + table + " where " + pk + " = ?", id);
        assertEquals(table + "." + field + " 应同步一致（pk=" + id + "）", sourceValue, targetValue);
    }

    private String sourceExtend(String patientCode, String column) throws SQLException {
        return queryString(wjDataSource,
                "select vpe." + column + " from VocaPatientExtend vpe "
                        + "join VocaPatient vp on vp.ID_Patient = vpe.ID_Patient where vp.PatientCode = ?", patientCode);
    }

    private String targetExtend(Integer idPatient, String column) throws SQLException {
        return queryString(trDataSource,
                "select " + column + " from VocaPatientExtend where ID_Patient = ?", idPatient);
    }

    private String sourceExtendValue(String patientCode, String column) throws SQLException {
        return queryString(wjDataSource,
                "select e." + column + " from ElecAudioMetryExtend e "
                        + "join VocaPatient vp on vp.ID_Patient = e.id_patient where vp.PatientCode = ?", patientCode);
    }

    private String targetExtendValue(Integer idPatient, String column) throws SQLException {
        return queryString(trDataSource,
                "select " + column + " from ElecAudioMetryExtend where id_patient = ?", idPatient);
    }

    private List<String> sourceAudiometryPoints(String patientCode) throws SQLException {
        return audiometryPoints(wjDataSource,
                "select x.ear, x.conduct_type, x.freq, x.volume, x.fix, x.is_shield, x.is_resp "
                        + "from VocaPatientElectricalAudiometry x join VocaPatient vp on vp.ID_Patient = x.id_patient "
                        + "where vp.PatientCode = ?", patientCode);
    }

    private List<String> targetAudiometryPoints(Integer idPatient) throws SQLException {
        return audiometryPoints(trDataSource,
                "select ear, conduct_type, freq, volume, fix, is_shield, is_resp "
                        + "from VocaPatientElectricalAudiometry where id_patient = ?", idPatient);
    }

    private List<String> audiometryPoints(DataSource ds, String sql, Object param) throws SQLException {
        List<String> rows = new ArrayList<>();
        try (Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, param);
            try (ResultSet r = ps.executeQuery()) {
                while (r.next()) {
                    StringBuilder sb = new StringBuilder();
                    for (int i = 1; i <= 7; i++) {
                        sb.append(r.getString(i)).append('|');
                    }
                    rows.add(sb.toString());
                }
            }
        }
        Collections.sort(rows);
        return rows;
    }

    private Set<Integer> pkSet(DataSource ds, String table, String pk, String extraWhere) throws SQLException {
        Set<Integer> ids = new LinkedHashSet<>();
        String sql = "select " + pk + " from " + table + (extraWhere == null ? "" : " where " + extraWhere);
        try (Connection c = ds.getConnection(); Statement s = c.createStatement(); ResultSet r = s.executeQuery(sql)) {
            while (r.next()) {
                ids.add(r.getInt(1));
            }
        }
        return ids;
    }

    private int count(DataSource ds, String sql, Object... params) throws SQLException {
        try (Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet r = ps.executeQuery()) {
                r.next();
                return r.getInt(1);
            }
        }
    }

    private int duplicatedCodesAmong(DataSource ds, Set<String> codes, String scope) throws SQLException {
        if (codes.isEmpty()) {
            return 0;
        }
        StringBuilder placeholders = new StringBuilder();
        for (int i = 0; i < codes.size(); i++) {
            placeholders.append(i == 0 ? "?" : ",?");
        }
        String sql = "select count(*) from (select type_code from sys_code_type where " + scope
                + " and type_code in (" + placeholders + ") group by type_code, parent_type_code having count(*) > 1) t";
        try (Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            int index = 1;
            for (String code : codes) {
                ps.setString(index++, code);
            }
            try (ResultSet r = ps.executeQuery()) {
                r.next();
                return r.getInt(1);
            }
        }
    }

    private boolean existsPatient(String patientCode) throws SQLException {
        return queryInt(trDataSource, "select ID_Patient from VocaPatient where patientThirdCode = ?", patientCode) != null;
    }

    private Integer queryInt(DataSource ds, String sql, Object param) throws SQLException {        try (Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, param);
            try (ResultSet r = ps.executeQuery()) {
                return r.next() ? r.getInt(1) : null;
            }
        }
    }

    private String queryString(DataSource ds, String sql, Object param) throws SQLException {
        try (Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, param);
            try (ResultSet r = ps.executeQuery()) {
                return r.next() ? r.getString(1) : null;
            }
        }
    }

    private void assumePasswordProvided() {
        Assume.assumeTrue("未提供 -Docd.test.tr.password / -Docd.test.wj.password，跳过真实库联调用例",
                !sys("ocd.test.tr.password", "").isEmpty() && !sys("ocd.test.wj.password", "").isEmpty());
    }
}
