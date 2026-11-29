package com.hjk.init.hems.hemsinterface.service.common;

import com.alibaba.fastjson.JSON;
import com.hjk.init.hems.hemsinterface.domain.bo.DeptInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ExamItemCheckUrl;
import com.hjk.init.hems.hemsinterface.domain.bo.ExamItemInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.FeeItemInfoRequest;
import com.hjk.init.hems.hemsinterface.util.MD5Util;
import com.hjk.init.hems.hemsinterface.util.Md5Exclude;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

public class PatientExamResultDataEntryMd5Test {

    @Test
    public void sameDeptDataWithDifferentOrderShouldHaveSameMd5() {
        String md5A = PatientExamResultDataEntry.buildStableDeptInfoMd5(Arrays.asList(
                dept("102", "内科", fee("200", "内科检查",
                        exam("3002", "发育状况", "正常"),
                        exam("3001", "婚姻史", "已婚"))),
                dept("101", "一般检查", fee("100", "一般检查",
                        exam("1002", "身高", "170"),
                        exam("1001", "体重", "70")))));

        String md5B = PatientExamResultDataEntry.buildStableDeptInfoMd5(Arrays.asList(
                dept("101", "一般检查", fee("100", "一般检查",
                        exam("1001", "体重", "70"),
                        exam("1002", "身高", "170"))),
                dept("102", "内科", fee("200", "内科检查",
                        exam("3001", "婚姻史", "已婚"),
                        exam("3002", "发育状况", "正常")))));

        assertEquals(md5A, md5B);
    }

    @Test
    public void changedDeptDataShouldHaveDifferentMd5() {
        String md5A = PatientExamResultDataEntry.buildStableDeptInfoMd5(Collections.singletonList(
                dept("102", "内科", fee("200", "内科检查",
                        exam("3001", "婚姻史", "已婚")))));

        String md5B = PatientExamResultDataEntry.buildStableDeptInfoMd5(Collections.singletonList(
                dept("102", "内科", fee("200", "内科检查",
                        exam("3001", "婚姻史", "未婚")))));

        assertNotEquals(md5A, md5B);
    }

    @Test
    public void emptyDeptDataShouldHaveStableMd5() {
        assertEquals(
                PatientExamResultDataEntry.buildStableDeptInfoMd5(null),
                PatientExamResultDataEntry.buildStableDeptInfoMd5(Collections.emptyList()));
    }

    @Test
    public void stableMd5ShouldNotChangeOriginalOrder() {
        DeptInfoRequest deptInfo = dept("102", "内科", fee("200", "内科检查",
                exam("3002", "发育状况", "正常"),
                exam("3001", "婚姻史", "已婚")));

        PatientExamResultDataEntry.buildStableDeptInfoMd5(Collections.singletonList(deptInfo));

        assertEquals("3002", deptInfo.getFeeItemInfos().get(0).getExamItemInfos().get(0).getExamItemId());
        assertEquals("3001", deptInfo.getFeeItemInfos().get(0).getExamItemInfos().get(1).getExamItemId());
    }

    @Test
    public void sameExamItemPicturesWithDifferentOrderShouldHaveSameMd5() {
        ExamItemInfoRequest examA = exam("918", "碳13呼气试验", "0.10",
                image("http://example.com/b.jpg", "1", "b.jpg"),
                image("http://example.com/a.jpg", "1", "a.jpg"));
        ExamItemInfoRequest examB = exam("918", "碳13呼气试验", "0.10",
                image("http://example.com/a.jpg", "1", "a.jpg"),
                image("http://example.com/b.jpg", "1", "b.jpg"));

        DeptInfoRequest deptInfoA = dept("1235", "C13", fee("622", "碳13呼气试验", examA));
        DeptInfoRequest deptInfoB = dept("1235", "C13", fee("622", "碳13呼气试验", examB));

        assertNotEquals(
                MD5Util.getMD5(JSON.toJSONString(Collections.singletonList(deptInfoA))),
                MD5Util.getMD5(JSON.toJSONString(Collections.singletonList(deptInfoB))));
        assertEquals(
                PatientExamResultDataEntry.buildStableDeptInfoMd5(Collections.singletonList(deptInfoA)),
                PatientExamResultDataEntry.buildStableDeptInfoMd5(Collections.singletonList(deptInfoB)));
    }

    @Test
    public void patient26041600084InternalMedicineLogDataShouldHaveStableMd5() {
        DeptInfoRequest deptInfoA = patient26041600084InternalMedicine(
                exam("55", "其它", null),
                exam("44", "发育状况", "正常"),
                exam("33", "婚姻史", "已婚"),
                exam("56", "诊断与建议", "监测心率，已告知本人，及时心脏内科就诊，建议Holter检查"),
                exam("45", "营养状况", "良好"),
                exam("34", "个人史", "不吸烟;偶尔饮酒"),
                exam("46", "肺部、胸膜", "未见明显异常"),
                exam("35", "心理", "无"),
                exam("47", "心音", "未闻及明显异常"),
                exam("36", "睡眠情况", "正常"),
                exam("48", "心脏节律*", "整齐"),
                exam("37", "接触史", "否认肝炎、结核病接触史"),
                exam("49", "腹部触诊", "未见异常"),
                exam("38", "家族史", "冠状动脉粥样硬化性心脏病"),
                exam("39", "过敏史", "否认药物过敏史"),
                exam("50", "肝触诊", "未触及"),
                exam("51", "脾触诊", "未触及"),
                exam("40", "输血史", "否认输血史"),
                exam("52", "胆囊触诊", "未触及"),
                exam("41", "既往史", "长跑16年，心动过缓史"),
                exam("53", "双肾区叩诊", "无叩击痛"),
                exam("42", "现症状", "未诉不适症状"),
                exam("54", "神经系统", "未见明显异常"),
                exam("43", "心率", "45"));

        DeptInfoRequest deptInfoB = patient26041600084InternalMedicine(
                exam("44", "发育状况", "正常"),
                exam("55", "其它", null),
                exam("33", "婚姻史", "已婚"),
                exam("45", "营养状况", "良好"),
                exam("56", "诊断与建议", "监测心率，已告知本人，及时心脏内科就诊，建议Holter检查"),
                exam("34", "个人史", "不吸烟;偶尔饮酒"),
                exam("46", "肺部、胸膜", "未见明显异常"),
                exam("35", "心理", "无"),
                exam("47", "心音", "未闻及明显异常"),
                exam("36", "睡眠情况", "正常"),
                exam("48", "心脏节律*", "整齐"),
                exam("37", "接触史", "否认肝炎、结核病接触史"),
                exam("49", "腹部触诊", "未见异常"),
                exam("38", "家族史", "冠状动脉粥样硬化性心脏病"),
                exam("39", "过敏史", "否认药物过敏史"),
                exam("50", "肝触诊", "未触及"),
                exam("51", "脾触诊", "未触及"),
                exam("40", "输血史", "否认输血史"),
                exam("52", "胆囊触诊", "未触及"),
                exam("41", "既往史", "长跑16年，心动过缓史"),
                exam("42", "现症状", "未诉不适症状"),
                exam("53", "双肾区叩诊", "无叩击痛"),
                exam("43", "心率", "45"),
                exam("54", "神经系统", "未见明显异常"));

        assertNotEquals(
                MD5Util.getMD5(JSON.toJSONString(Collections.singletonList(deptInfoA))),
                MD5Util.getMD5(JSON.toJSONString(Collections.singletonList(deptInfoB))));
        assertEquals(
                PatientExamResultDataEntry.buildStableDeptInfoMd5(Collections.singletonList(deptInfoA)),
                PatientExamResultDataEntry.buildStableDeptInfoMd5(Collections.singletonList(deptInfoB)));
    }

    @Test
    public void annotatedFieldsChangeShouldNotAffectMd5() throws Exception {
        // 构造一条完整的 科室-收费项-检查项-影像 数据
        DeptInfoRequest root = dept("102", "内科", fee("200", "内科检查",
                exam("3001", "婚姻史", "已婚", image("http://example.com/a.jpg", "1", "a.jpg"))));
        String baseMd5 = PatientExamResultDataEntry.buildStableDeptInfoMd5(Collections.singletonList(root));
        assertMd5UnchangedWhenAnnotatedFieldsChange(root, baseMd5);
    }

    /**
     * 注解驱动校验：逐一改动对象树中所有被 {@link Md5Exclude} 标注的字段（含从 null 改为有值），
     * 每次改动后 MD5 必须与基准值一致。注解边界调整后本用例自动跟随，无需同步测试代码。
     */
    private static void assertMd5UnchangedWhenAnnotatedFieldsChange(DeptInfoRequest root, String baseMd5) throws Exception {
        walkAnnotatedFields(root, root, baseMd5);
    }

    private static void walkAnnotatedFields(DeptInfoRequest root, Object node, String baseMd5) throws Exception {
        if (node == null) {
            return;
        }
        if (node instanceof List) {
            for (Object item : (List<?>) node) {
                walkAnnotatedFields(root, item, baseMd5);
            }
            return;
        }
        for (Field field : node.getClass().getDeclaredFields()) {
            field.setAccessible(true);
            if (field.isAnnotationPresent(Md5Exclude.class)) {
                Object oldValue = field.get(node);
                Object changedValue = changedTestValue(oldValue);
                if (changedValue != null && !java.util.Objects.equals(oldValue, changedValue)) {
                    field.set(node, changedValue);
                    assertEquals(baseMd5,
                            PatientExamResultDataEntry.buildStableDeptInfoMd5(Collections.singletonList(root)));
                    field.set(node, oldValue); // 还原，保证后续字段在相同基准上校验
                }
            } else if (List.class.isAssignableFrom(field.getType())) {
                Object value = field.get(node);
                if (value instanceof List) {
                    for (Object item : (List<?>) value) {
                        walkAnnotatedFields(root, item, baseMd5);
                    }
                }
            }
        }
    }

    private static Object changedTestValue(Object oldValue) {
        if (oldValue == null) {
            return "changed";
        }
        if (oldValue instanceof String) {
            return oldValue + "_x";
        }
        if (oldValue instanceof Integer) {
            return (Integer) oldValue + 1;
        }
        if (oldValue instanceof Boolean) {
            return !(Boolean) oldValue;
        }
        return null;
    }

    @Test
    public void classifyBlankStoredShouldBackfill() {
        assertEquals(PatientExamResultDataEntry.Md5SyncAction.BACKFILL,
                PatientExamResultDataEntry.classifyMd5Action(null, "aa11", null));
        assertEquals(PatientExamResultDataEntry.Md5SyncAction.BACKFILL,
                PatientExamResultDataEntry.classifyMd5Action("", "aa11", null));
    }

    @Test
    public void classifyPrefixedStoredShouldCompareNewMd5Directly() {
        assertEquals(PatientExamResultDataEntry.Md5SyncAction.NO_CHANGE,
                PatientExamResultDataEntry.classifyMd5Action("v2:aa11", "aa11", null));
        assertEquals(PatientExamResultDataEntry.Md5SyncAction.NEED_REIMPORT,
                PatientExamResultDataEntry.classifyMd5Action("v2:bb22", "aa11", null));
    }

    @Test
    public void classifyLegacyStoredShouldUpgradeOnlyWhenUnchanged() {
        assertEquals(PatientExamResultDataEntry.Md5SyncAction.UPGRADE_ONLY,
                PatientExamResultDataEntry.classifyMd5Action("33ff", "aa11", "33ff"));
        assertEquals(PatientExamResultDataEntry.Md5SyncAction.NEED_REIMPORT,
                PatientExamResultDataEntry.classifyMd5Action("33ff", "aa11", "44ee"));
    }

    @Test
    public void unprefixedBusinessMd5ShouldUpgradeWithoutReimport() {
        assertEquals(PatientExamResultDataEntry.Md5SyncAction.UPGRADE_ONLY,
                PatientExamResultDataEntry.classifyMd5Action("aa11", "aa11", "legacy-value"));
    }

    @Test
    public void legacyStoredUnchangedBusinessShouldBeUpgradeOnly() {
        List<DeptInfoRequest> deptInfos = Collections.singletonList(
                dept("102", "内科", fee("200", "内科检查", exam("3001", "婚姻史", "已婚"))));
        // 存量 = 历史旧算法MD5（完整序列化，含字典/展示字段）
        String storedLegacy = PatientExamResultDataEntry.buildLegacyDeptInfoMd5(deptInfos);
        // 本次入参业务数据未变 → 新算法MD5与存量不同，但旧算法重算值与存量一致 → 仅升级、不清理不重跑
        String newMd5 = PatientExamResultDataEntry.buildStableDeptInfoMd5(deptInfos);
        assertEquals(PatientExamResultDataEntry.Md5SyncAction.UPGRADE_ONLY,
                PatientExamResultDataEntry.classifyMd5Action(storedLegacy, newMd5, storedLegacy));
    }

    @Test
    public void legacyStoredChangedBusinessShouldNeedReimport() {
        List<DeptInfoRequest> original = Collections.singletonList(
                dept("102", "内科", fee("200", "内科检查", exam("3001", "婚姻史", "已婚"))));
        String storedLegacy = PatientExamResultDataEntry.buildLegacyDeptInfoMd5(original);

        // 本次入参检查结果业务数据发生变化
        List<DeptInfoRequest> changed = Collections.singletonList(
                dept("102", "内科", fee("200", "内科检查", exam("3001", "婚姻史", "未婚"))));
        String newMd5 = PatientExamResultDataEntry.buildStableDeptInfoMd5(changed);
        String changedLegacy = PatientExamResultDataEntry.buildLegacyDeptInfoMd5(changed);
        assertNotEquals(storedLegacy, changedLegacy);
        assertEquals(PatientExamResultDataEntry.Md5SyncAction.NEED_REIMPORT,
                PatientExamResultDataEntry.classifyMd5Action(storedLegacy, newMd5, changedLegacy));
    }

    private static DeptInfoRequest patient26041600084InternalMedicine(ExamItemInfoRequest... examItems) {
        DeptInfoRequest request = dept("6", "内科", fee("4", "内科检查", examItems));
        request.setDeptCode("6");
        request.setDepartType("OTHER");
        request.setSortNo("102");
        request.setSummary("1.家族史: 冠状动脉粥样硬化性心脏病;\r\n"
                + "2.既往史: 长跑16年，心动过缓史;\r\n"
                + "3.诊断与建议: 监测心率，已告知本人，及时心脏内科就诊，建议Holter检查。");
        request.setSummaryTime("2026-04-30 13:20:16");
        return request;
    }

    private static DeptInfoRequest dept(String id, String name, FeeItemInfoRequest... feeItems) {
        DeptInfoRequest request = new DeptInfoRequest();
        request.setDeptId(id);
        request.setDeptName(name);
        request.setFeeItemInfos(Arrays.asList(feeItems));
        return request;
    }

    private static FeeItemInfoRequest fee(String id, String name, ExamItemInfoRequest... examItems) {
        FeeItemInfoRequest request = new FeeItemInfoRequest();
        request.setFeeItemId(id);
        request.setFeeItemCode(id);
        request.setFeeItemName(name);
        request.setIsExamine("1");
        request.setExamItemInfos(Arrays.asList(examItems));
        return request;
    }

    private static ExamItemInfoRequest exam(String id, String name, String value) {
        ExamItemInfoRequest request = new ExamItemInfoRequest();
        request.setExamItemId(id);
        request.setExamItemName(name);
        request.setExamItemValue(value);
        return request;
    }

    private static ExamItemInfoRequest exam(String id, String name, String value, ExamItemCheckUrl... checkUrls) {
        ExamItemInfoRequest request = exam(id, name, value);
        request.setExamItemCheckUrls(Arrays.asList(checkUrls));
        return request;
    }

    private static ExamItemCheckUrl image(String url, String type, String name) {
        ExamItemCheckUrl request = new ExamItemCheckUrl();
        request.setExamCheckFileUrl(url);
        request.setExamCheckFileType(type);
        request.setExamCheckFileName(name);
        return request;
    }
}
