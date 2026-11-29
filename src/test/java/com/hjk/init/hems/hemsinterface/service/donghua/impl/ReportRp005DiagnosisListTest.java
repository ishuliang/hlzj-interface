package com.hjk.init.hems.hemsinterface.service.donghua.impl;

import com.google.common.collect.Lists;
import com.hjk.init.hems.hemsinterface.domain.bo.donghua.ConclusionAndSuggestParam;
import com.hjk.init.hems.hemsinterface.domain.bo.donghua.ReportPushParam;
import com.hjk.init.hems.hemsinterface.domain.dto.common.ReportPushDTO;
import com.hjk.init.hems.hemsinterface.domain.tr.DictConclusion;
import com.hjk.init.hems.hemsinterface.domain.tr.DictDepart;
import com.hjk.init.hems.hemsinterface.domain.tr.ThirdDictConclusion;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientDepart;
import com.hjk.init.hems.hemsinterface.domain.tr.Vocapatientconclusion;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictDepartMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.ThirdDictConclusionMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocaPatientDepartMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocapatientconclusionMapper;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;
import tk.mybatis.mapper.entity.Config;
import tk.mybatis.mapper.entity.Example;
import tk.mybatis.mapper.mapperhelper.EntityHelper;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * RP005(回传总检结果) diagnosisList 组装单测
 * 校验字段：DHDictionaryId / sort / stationCode / diagnosisCode(优先 ID_Conclusion，空则 ID_PATIENTCONCLUSION) /
 * diagnosisDesc / advice / HepatitisBFlag(固定0) / positiveResult(vpc.conclusionBasis)
 */
public class ReportRp005DiagnosisListTest {

    private ConclusionAndSuggestParam conclusion(String dhdictionaryId, String order, String name, String suggest,
                                                 String conclusionBasis, String idConclusion,
                                                 String patientConclusionId, String stationCode) {
        ConclusionAndSuggestParam c = new ConclusionAndSuggestParam();
        c.setDhdictionaryId(dhdictionaryId);
        c.setConclusionOrder(order);
        c.setConclusionName(name);
        c.setSuggest(suggest);
        c.setConclusionBasis(conclusionBasis);
        c.setIdConclusion(idConclusion);
        c.setPatientConclusionId(patientConclusionId);
        c.setStationCode(stationCode);
        return c;
    }

    @Test
    public void shouldBuildDiagnosisListWithMappingRules() {
        ReportPushParam param = new ReportPushParam();
        param.setConclusionAndSuggest(Lists.newArrayList(
                // ID_Conclusion 有值 → diagnosisCode 取它
                conclusion("DH001", "1", "【脂肪肝】", "建议控制体重、忌酒", "ALT:80;TG:3.97", "1001", "90001", "303"),
                // ID_Conclusion 为空 → diagnosisCode 回退 ID_PATIENTCONCLUSION；stationCode 为空
                conclusion("DH002", "2", "【血压偏高】", "低盐饮食，心内科随诊", null, null, "90002", null),
                null
        ));

        List<Map<String, Object>> list = ReportDataServiceImpl.buildDiagnosisList(param);

        Assert.assertEquals("空元素应跳过", 2, list.size());

        Map<String, Object> first = list.get(0);
        Assert.assertEquals("DH001", first.get("DHDictionaryId"));
        Assert.assertEquals("diagnosisCode 取 ID_Conclusion", "1001", first.get("diagnosisCode"));
        Assert.assertEquals("stationCode 取 vpd.thirdIdDepart", "303", first.get("stationCode"));
        Assert.assertEquals("1", first.get("sort"));
        Assert.assertEquals("【脂肪肝】", first.get("diagnosisDesc"));
        Assert.assertEquals("建议控制体重、忌酒", first.get("advice"));
        Assert.assertEquals("乙肝标记固定 0", "0", first.get("HepatitisBFlag"));
        Assert.assertEquals("阳性结果值取 vpc.conclusionBasis", "ALT:80;TG:3.97", first.get("positiveResult"));

        Map<String, Object> second = list.get(1);
        Assert.assertEquals("DH002", second.get("DHDictionaryId"));
        Assert.assertEquals("ID_Conclusion 为空时回退 ID_PATIENTCONCLUSION", "90002", second.get("diagnosisCode"));
        Assert.assertNull("stationCode 为空时保持空", second.get("stationCode"));
        Assert.assertNull("conclusionBasis 为空时 positiveResult 为空", second.get("positiveResult"));
        Assert.assertEquals("0", second.get("HepatitisBFlag"));
    }

    @Test
    public void shouldFallbackWhenIdConclusionBlank() {
        ConclusionAndSuggestParam c = conclusion("DH003", "3", "【超重】", "控制体重", "BMI:28", "   ", "90003", "101");
        ReportPushParam param = new ReportPushParam();
        param.setConclusionAndSuggest(Lists.newArrayList(c));
        Map<String, Object> item = ReportDataServiceImpl.buildDiagnosisList(param).get(0);
        Assert.assertEquals("空白 ID_Conclusion 也回退", "90003", item.get("diagnosisCode"));
        Assert.assertEquals("101", item.get("stationCode"));
        Assert.assertEquals("BMI:28", item.get("positiveResult"));
    }

    @Test
    public void shouldReturnEmptyWhenNoConclusions() {
        Assert.assertTrue(ReportDataServiceImpl.buildDiagnosisList(null).isEmpty());
        Assert.assertTrue(ReportDataServiceImpl.buildDiagnosisList(new ReportPushParam()).isEmpty());
    }

    @Test
    public void shouldPutExplanationBeforeSuggestionInDonghuaAdvice() {
        Config config = new Config();
        EntityHelper.initEntityNameMap(Vocapatientconclusion.class, config);
        EntityHelper.initEntityNameMap(VocaPatientDepart.class, config);
        EntityHelper.initEntityNameMap(ThirdDictConclusion.class, config);
        EntityHelper.initEntityNameMap(DictConclusion.class, config);

        Vocapatientconclusion conclusion = new Vocapatientconclusion();
        conclusion.setConclusionName("甲状腺结节");
        conclusion.setAnalysis("解释内容");
        conclusion.setSuggest("建议内容");

        DictDepartMapper departMapper = Mockito.mock(DictDepartMapper.class);
        VocapatientconclusionMapper conclusionMapper = Mockito.mock(VocapatientconclusionMapper.class);
        ThirdDictConclusionMapper thirdConclusionMapper = Mockito.mock(ThirdDictConclusionMapper.class);
        VocaPatientDepartMapper patientDepartMapper = Mockito.mock(VocaPatientDepartMapper.class);
        Mockito.when(departMapper.selectAll()).thenReturn(Collections.<DictDepart>emptyList());
        Mockito.when(conclusionMapper.selectByExample(Mockito.any(Example.class)))
                .thenReturn(Collections.singletonList(conclusion));
        Mockito.when(thirdConclusionMapper.selectByExample(Mockito.any(Example.class)))
                .thenReturn(Collections.emptyList());
        Mockito.when(patientDepartMapper.selectByExample(Mockito.any(Example.class)))
                .thenReturn(Collections.emptyList());

        ReportDataServiceImpl service = new ReportDataServiceImpl();
        ReflectionTestUtils.setField(service, "dictdepartMapper", departMapper);
        ReflectionTestUtils.setField(service, "vocapatientconclusionMapper", conclusionMapper);
        ReflectionTestUtils.setField(service, "thirdDictConclusionMapper", thirdConclusionMapper);
        ReflectionTestUtils.setField(service, "vocaPatientDepartMapper", patientDepartMapper);
        ReportPushDTO request = new ReportPushDTO();
        request.setIdPatient(1);
        ReportPushParam param = new ReportPushParam();

        ReflectionTestUtils.invokeMethod(service, "setConclusion", param, request);

        Assert.assertEquals("解释内容\n\n建议内容",
                ReportDataServiceImpl.buildDiagnosisList(param).get(0).get("advice"));
        Assert.assertEquals("解释内容", param.getConclusionAndSuggest().get(0).getDiseaseExplain());
    }

    /**
     * 合并结论(ID_Depart 为空)：stationCode 回退取子结论科室，
     * 且按子结论ID升序跳过取不到三方编码的子结论。
     */
    @Test
    public void shouldUseChildConclusionStationCodeWhenMergedIdDepartMissing() {
        Vocapatientconclusion merged = conclusion(1, null, 1, null, "【脂肪肝合并】", "1");
        // 子结论ID升序：11(科室101无三方编码) → 12(科室102有) → 13(科室103有)，应取 12
        List<Vocapatientconclusion> children = Lists.newArrayList(
                conclusion(11, 101, 2, 1, "子结论A", "1"),
                conclusion(12, 102, 2, 1, "子结论B", "2"),
                conclusion(13, 103, 2, 1, "子结论C", "3"));
        List<VocaPatientDepart> departs = Lists.newArrayList(
                patientDepart(102, "DH-D102"),
                patientDepart(103, "DH-D103"));

        ReportDataServiceImpl service = mockService(
                Collections.singletonList(merged), children, departs);
        ReportPushParam param = new ReportPushParam();

        ReflectionTestUtils.invokeMethod(service, "setConclusion", param, request());

        Assert.assertEquals("合并结论自身科室为空时取子结论科室",
                "DH-D102", param.getConclusionAndSuggest().get(0).getStationCode());
        Assert.assertEquals("RP005 diagnosisList.stationCode 同步生效",
                "DH-D102", ReportDataServiceImpl.buildDiagnosisList(param).get(0).get("stationCode"));
    }

    /**
     * 合并结论自身 ID_Depart 有值：仍优先用自身科室，不回退子结论。
     */
    @Test
    public void shouldPreferOwnStationCodeForMergedConclusion() {
        Vocapatientconclusion merged = conclusion(2, 200, 1, null, "【高血压合并】", "1");
        List<Vocapatientconclusion> children = Collections.singletonList(
                conclusion(21, 201, 2, 2, "子结论", "1"));
        List<VocaPatientDepart> departs = Lists.newArrayList(
                patientDepart(200, "DH-D200"),
                patientDepart(201, "DH-D201"));

        ReportDataServiceImpl service = mockService(
                Collections.singletonList(merged), children, departs);
        ReportPushParam param = new ReportPushParam();

        ReflectionTestUtils.invokeMethod(service, "setConclusion", param, request());

        Assert.assertEquals("合并结论自身科室可解析时优先取自身",
                "DH-D200", param.getConclusionAndSuggest().get(0).getStationCode());
    }

    /**
     * 非合并结论 ID_Depart 为空：最终赋值兜底为 101，且不触发子结论查询。
     */
    @Test
    public void shouldFallbackToDefaultStationCodeForNonMergedConclusionWithoutDepart() {
        Vocapatientconclusion normal = conclusion(3, null, 0, null, "【超重】", "1");

        VocapatientconclusionMapper conclusionMapper = Mockito.mock(VocapatientconclusionMapper.class);
        Mockito.when(conclusionMapper.selectByExample(Mockito.any(Example.class)))
                .thenReturn(Collections.singletonList(normal));
        ReportDataServiceImpl service = mockService(conclusionMapper, Collections.emptyList());
        ReportPushParam param = new ReportPushParam();

        ReflectionTestUtils.invokeMethod(service, "setConclusion", param, request());

        Mockito.verify(conclusionMapper, Mockito.times(1)).selectByExample(Mockito.any(Example.class));
        Assert.assertEquals("非合并结论无科室时兜底 101",
                "101", param.getConclusionAndSuggest().get(0).getStationCode());
    }

    /**
     * 合并结论 ID_Depart 为空且查不到子结论：最终赋值兜底为 101，不抛异常。
     */
    @Test
    public void shouldFallbackToDefaultStationCodeWhenMergedConclusionHasNoChild() {
        Vocapatientconclusion merged = conclusion(4, null, 1, null, "【甲状腺结节合并】", "1");

        ReportDataServiceImpl service = mockService(
                Collections.singletonList(merged), Collections.emptyList(),
                Collections.emptyList());
        ReportPushParam param = new ReportPushParam();

        ReflectionTestUtils.invokeMethod(service, "setConclusion", param, request());

        Assert.assertEquals("合并结论无子结论时兜底 101",
                "101", param.getConclusionAndSuggest().get(0).getStationCode());
    }

    /**
     * 合并结论有子结论，但子结论科室都解析不出三方编码：最终赋值兜底为 101。
     */
    @Test
    public void shouldFallbackToDefaultStationCodeWhenChildDepartUnresolved() {
        Vocapatientconclusion merged = conclusion(5, null, 1, null, "【肺结节合并】", "1");
        List<Vocapatientconclusion> children = Lists.newArrayList(
                conclusion(51, 501, 2, 5, "子结论A", "1"),
                conclusion(52, 502, 2, 5, "子结论B", "2"));
        // 501/502 均未配置 thirdIdDepart
        List<VocaPatientDepart> departs = Lists.newArrayList(
                patientDepart(501, " "),
                patientDepart(502, ""));

        ReportDataServiceImpl service = mockService(
                Collections.singletonList(merged), children, departs);
        ReportPushParam param = new ReportPushParam();

        ReflectionTestUtils.invokeMethod(service, "setConclusion", param, request());

        Assert.assertEquals("子结论科室均无三方编码时兜底 101",
                "101", param.getConclusionAndSuggest().get(0).getStationCode());
        Assert.assertEquals("RP005 diagnosisList.stationCode 同步兜底",
                "101", ReportDataServiceImpl.buildDiagnosisList(param).get(0).get("stationCode"));
    }

    private ReportPushDTO request() {
        ReportPushDTO request = new ReportPushDTO();
        request.setIdPatient(1);
        return request;
    }

    private Vocapatientconclusion conclusion(int id, Integer idDepart, Integer isMerge,
                                             Integer mergeParentId, String name, String displayOrder) {
        Vocapatientconclusion c = new Vocapatientconclusion();
        c.setIdPatientconclusion(id);
        c.setIdDepart(idDepart);
        c.setIsMerge(isMerge);
        c.setIDPatientConclusionMerge(mergeParentId);
        c.setConclusionName(name);
        c.setDisplayOrder(displayOrder);
        c.setAnalysis("解释");
        c.setSuggest("建议");
        return c;
    }

    private VocaPatientDepart patientDepart(int idDepart, String thirdIdDepart) {
        VocaPatientDepart vpd = new VocaPatientDepart();
        vpd.setIdDepart(idDepart);
        vpd.setThirdIdDepart(thirdIdDepart);
        return vpd;
    }

    /**
     * 构建 setConclusion 所需的 mock 环境：父结论查询返回 parents，
     * 子结论查询返回 children；children 为 null 时仅返回 parents。
     */
    private ReportDataServiceImpl mockService(List<Vocapatientconclusion> parents,
                                              List<Vocapatientconclusion> children,
                                              List<VocaPatientDepart> departs) {
        EntityHelper.initEntityNameMap(Vocapatientconclusion.class, new Config());
        EntityHelper.initEntityNameMap(VocaPatientDepart.class, new Config());
        EntityHelper.initEntityNameMap(ThirdDictConclusion.class, new Config());
        EntityHelper.initEntityNameMap(DictConclusion.class, new Config());

        VocapatientconclusionMapper conclusionMapper = Mockito.mock(VocapatientconclusionMapper.class);
        if (children == null) {
            Mockito.when(conclusionMapper.selectByExample(Mockito.any(Example.class)))
                    .thenReturn(parents);
        } else {
            Mockito.when(conclusionMapper.selectByExample(Mockito.any(Example.class)))
                    .thenReturn(parents, children);
        }
        return mockService(conclusionMapper, departs);
    }

    private ReportDataServiceImpl mockService(VocapatientconclusionMapper conclusionMapper,
                                              List<VocaPatientDepart> departs) {
        EntityHelper.initEntityNameMap(Vocapatientconclusion.class, new Config());
        EntityHelper.initEntityNameMap(VocaPatientDepart.class, new Config());
        EntityHelper.initEntityNameMap(ThirdDictConclusion.class, new Config());
        EntityHelper.initEntityNameMap(DictConclusion.class, new Config());

        DictDepartMapper departMapper = Mockito.mock(DictDepartMapper.class);
        ThirdDictConclusionMapper thirdConclusionMapper = Mockito.mock(ThirdDictConclusionMapper.class);
        VocaPatientDepartMapper patientDepartMapper = Mockito.mock(VocaPatientDepartMapper.class);
        Mockito.when(departMapper.selectAll()).thenReturn(Collections.<DictDepart>emptyList());
        Mockito.when(thirdConclusionMapper.selectByExample(Mockito.any(Example.class)))
                .thenReturn(Collections.<ThirdDictConclusion>emptyList());
        Mockito.when(patientDepartMapper.selectByExample(Mockito.any(Example.class)))
                .thenReturn(departs);

        ReportDataServiceImpl service = new ReportDataServiceImpl();
        ReflectionTestUtils.setField(service, "dictdepartMapper", departMapper);
        ReflectionTestUtils.setField(service, "vocapatientconclusionMapper", conclusionMapper);
        ReflectionTestUtils.setField(service, "thirdDictConclusionMapper", thirdConclusionMapper);
        ReflectionTestUtils.setField(service, "vocaPatientDepartMapper", patientDepartMapper);
        return service;
    }
}
