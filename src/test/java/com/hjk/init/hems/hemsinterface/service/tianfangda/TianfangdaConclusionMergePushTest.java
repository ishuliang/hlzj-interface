package com.hjk.init.hems.hemsinterface.service.tianfangda;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.google.common.collect.Lists;
import com.hjk.init.hems.hemsinterface.domain.bo.ApiResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.ConclusionAndSuggestParam;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.ReportPushParam;
import com.hjk.init.hems.hemsinterface.domain.dto.common.ReportPushDTO;
import com.hjk.init.hems.hemsinterface.domain.tr.DictConclusion;
import com.hjk.init.hems.hemsinterface.domain.tr.DictDepart;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatient;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientCheckDepartConflict;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientDepart;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientExamItem;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientFeeItem;
import com.hjk.init.hems.hemsinterface.domain.tr.Vocapatientconclusion;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictDepartMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocaPatientCheckDepartConflictMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocaPatientDepartMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocaPatientExamItemMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocaPatientFeeItemMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocapatientMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocapatientconclusionMapper;
import com.hjk.init.hems.hemsinterface.service.tianfangda.HealthProblemTypeNormalizer;
import com.hjk.init.hems.hemsinterface.service.tianfangda.impl.ExamDataServiceImpl;
import com.hjk.init.hems.hemsinterface.service.tianfangda.impl.ReportDataServiceImpl;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.test.util.ReflectionTestUtils;
import tk.mybatis.mapper.entity.Config;
import tk.mybatis.mapper.entity.Example;
import tk.mybatis.mapper.mapperhelper.EntityHelper;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 天方达结论推送：被合并结论（isMerge=2）一并推送，并补充 subDisplayOrder/subIsMaster/conclusionMergeBasis/addType 字段。
 */
@RunWith(MockitoJUnitRunner.Silent.class)
public class TianfangdaConclusionMergePushTest {

    private static final Integer ID_PATIENT = 1;

    @Mock
    private VocapatientconclusionMapper vocapatientconclusionMapper;
    @Mock
    private DictDepartMapper dictdepartMapper;
    @Mock
    private VocaPatientExamItemMapper vocaPatientExamItemMapper;
    @Mock
    private VocaPatientFeeItemMapper vocaPatientFeeItemMapper;
    @Mock
    private VocaPatientDepartMapper vocaPatientDepartMapper;
    @Mock
    private VocaPatientCheckDepartConflictMapper vocaPatientCheckDepartConflictMapper;
    @Mock
    private VocapatientMapper vocapatientMapper;

    private ReportDataServiceImpl reportDataService;
    private ExamDataServiceImpl examDataService;

    @Before
    public void setUp() {
        // 脱离 Spring 容器构建 Example 时需要实体元数据
        EntityHelper.initEntityNameMap(Vocapatientconclusion.class, new Config());
        EntityHelper.initEntityNameMap(VocaPatient.class, new Config());
        EntityHelper.initEntityNameMap(VocaPatientExamItem.class, new Config());
        EntityHelper.initEntityNameMap(VocaPatientFeeItem.class, new Config());
        EntityHelper.initEntityNameMap(VocaPatientDepart.class, new Config());
        EntityHelper.initEntityNameMap(VocaPatientCheckDepartConflict.class, new Config());
        EntityHelper.initEntityNameMap(DictConclusion.class, new Config());

        reportDataService = new ReportDataServiceImpl();
        ReflectionTestUtils.setField(reportDataService, "vocapatientconclusionMapper", vocapatientconclusionMapper);
        ReflectionTestUtils.setField(reportDataService, "dictdepartMapper", dictdepartMapper);
        ReflectionTestUtils.setField(reportDataService, "vocaPatientExamItemMapper", vocaPatientExamItemMapper);
        ReflectionTestUtils.setField(reportDataService, "vocaPatientFeeItemMapper", vocaPatientFeeItemMapper);
        ReflectionTestUtils.setField(reportDataService, "vocaPatientDepartMapper", vocaPatientDepartMapper);
        ReflectionTestUtils.setField(reportDataService, "vocaPatientCheckDepartConflictMapper", vocaPatientCheckDepartConflictMapper);

        examDataService = new ExamDataServiceImpl();
        ReflectionTestUtils.setField(examDataService, "vocapatientconclusionMapper", vocapatientconclusionMapper);
        ReflectionTestUtils.setField(examDataService, "dictdepartMapper", dictdepartMapper);
        ReflectionTestUtils.setField(examDataService, "vocapatientMapper", vocapatientMapper);

        DictDepart depart = new DictDepart();
        depart.setIdDepart(10);
        depart.setThirdIdDepart("D001");
        when(dictdepartMapper.selectAll()).thenReturn(Lists.newArrayList(depart));
        when(vocaPatientExamItemMapper.selectByExample(any(Example.class))).thenReturn(Collections.emptyList());
        when(vocaPatientFeeItemMapper.selectByExample(any(Example.class))).thenReturn(Collections.emptyList());
        when(vocaPatientDepartMapper.selectByExample(any(Example.class))).thenReturn(Collections.emptyList());
        when(vocaPatientCheckDepartConflictMapper.selectByExample(any(Example.class))).thenReturn(Collections.emptyList());
    }

    private Vocapatientconclusion conclusion(int id, int isMerge, Integer parentId, String displayOrder,
                                             Integer subDisplayOrder, Integer subIsMaster,
                                             String conclusionMergeBasis, Integer addType) {
        Vocapatientconclusion conclusion = new Vocapatientconclusion();
        conclusion.setIdPatientconclusion(id);
        conclusion.setIdPatient(ID_PATIENT);
        conclusion.setIdDepart(10);
        conclusion.setIsMerge(isMerge);
        conclusion.setIDPatientConclusionMerge(parentId);
        conclusion.setDisplayOrder(displayOrder);
        conclusion.setSubDisplayOrder(subDisplayOrder);
        conclusion.setSubIsMaster(subIsMaster);
        conclusion.setConclusionMergeBasis(conclusionMergeBasis);
        conclusion.setAddType(addType);
        conclusion.setConclusionName("结论" + id);
        conclusion.setAnalysis("解释" + id);
        conclusion.setSuggest("建议" + id);
        return conclusion;
    }

    /**
     * 正式推送（初检/终检共用 setConclusion）：三种结论全部进入报文，4 个新字段映射正确，查询不再按 isMerge 过滤。
     */
    @Test
    public void shouldPushMergedConclusionsWithNewFields() {
        Vocapatientconclusion normal = conclusion(1, 0, null, "1", 1, 0, "未合并依据", 1);
        Vocapatientconclusion mergeParent = conclusion(2, 1, null, "2", 2, 1, "合并依据", 2);
        Vocapatientconclusion mergedChild = conclusion(3, 2, 2, "3", 3, 0, "子结论依据", 3);

        // 第一次查询返回全部结论（含 isMerge=2）；第二次查询返回父结论下的子结论
        when(vocapatientconclusionMapper.selectByExample(any(Example.class)))
                .thenReturn(Lists.newArrayList(normal, mergeParent, mergedChild))
                .thenReturn(Lists.newArrayList(mergedChild));

        ReportPushDTO dto = new ReportPushDTO();
        dto.setIdPatient(ID_PATIENT);
        ReportPushParam param = new ReportPushParam();
        ReflectionTestUtils.invokeMethod(reportDataService, "setConclusion", param, dto);

        List<ConclusionAndSuggestParam> conclusionList = param.getConclusionAndSuggest();
        assertEquals("被合并结论也应推送", 3, conclusionList.size());
        assertEquals("被合并结论也应进入疾病信息", 3, param.getDiseaseInfo().size());

        Map<String, ConclusionAndSuggestParam> byId = conclusionList.stream()
                .collect(Collectors.toMap(ConclusionAndSuggestParam::getPatientConclusionId, Function.identity()));
        ConclusionAndSuggestParam childDto = byId.get("3");
        assertNotNull("被合并结论应出现在推送报文中", childDto);
        assertEquals(2, childDto.getIsMerge());
        assertEquals(2, childDto.getPPatientConclusionId());
        assertEquals(Integer.valueOf(3), childDto.getSubDisplayOrder());
        assertEquals(Integer.valueOf(0), childDto.getSubIsMaster());
        assertEquals("子结论依据", childDto.getConclusionMergeBasis());
        assertEquals(Integer.valueOf(3), childDto.getAddType());

        // 序列化断言：4 个新字段出现在 conclusionAndSuggest 节点
        JSONObject json = JSON.parseObject(JSON.toJSONString(param,
                SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullStringAsEmpty));
        JSONArray array = json.getJSONArray("conclusionAndSuggest");
        JSONObject childJson = null;
        for (int i = 0; i < array.size(); i++) {
            JSONObject item = array.getJSONObject(i);
            if ("3".equals(item.getString("patientConclusionId"))) {
                childJson = item;
                break;
            }
        }
        assertNotNull(childJson);
        assertEquals(Integer.valueOf(3), childJson.getInteger("subDisplayOrder"));
        assertEquals(Integer.valueOf(0), childJson.getInteger("subIsMaster"));
        assertEquals("子结论依据", childJson.getString("conclusionMergeBasis"));
        assertEquals(Integer.valueOf(3), childJson.getInteger("addType"));

        // 主查询条件不应再包含 isMerge
        ArgumentCaptor<Example> exampleCaptor = ArgumentCaptor.forClass(Example.class);
        verify(vocapatientconclusionMapper, atLeastOnce()).selectByExample(exampleCaptor.capture());
        Example mainExample = exampleCaptor.getAllValues().get(0);
        boolean hasIsMergeCondition = mainExample.getOredCriteria().stream()
                .flatMap(criteria -> criteria.getCriteria().stream())
                .anyMatch(criterion -> criterion.getCondition() != null
                        && criterion.getCondition().toUpperCase().contains("IS_MERGE"));
        assertFalse("正式推送不应再按 isMerge 过滤", hasIsMergeCondition);
    }

    /**
     * 正式推送必须把健康问题分类带到天方达报文，且对外只输出 1/2/3。
     */
    @Test
    public void shouldPushNormalizedHealthProblemTypeInConclusionPayload() {
        Vocapatientconclusion main = conclusion(1, 0, null, "1", 1, 0, "未合并依据", 1);
        main.setHealthProblemType(1);
        Vocapatientconclusion legacyOther = conclusion(2, 1, null, "2", 2, 1, "合并依据", 2);
        legacyOther.setHealthProblemType(4);
        Vocapatientconclusion fallbackSecondary = conclusion(3, 2, 2, "3", 3, 0, "子结论依据", 3);
        fallbackSecondary.setHealthProblemType(null);

        when(vocapatientconclusionMapper.selectByExample(any(Example.class)))
                .thenReturn(Lists.newArrayList(main, legacyOther, fallbackSecondary))
                .thenReturn(Lists.newArrayList(fallbackSecondary));

        ReportPushDTO dto = new ReportPushDTO();
        dto.setIdPatient(ID_PATIENT);
        ReportPushParam param = new ReportPushParam();
        ReflectionTestUtils.invokeMethod(reportDataService, "setConclusion", param, dto);

        JSONArray array = JSON.parseObject(JSON.toJSONString(param,
                SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullStringAsEmpty))
                .getJSONArray("conclusionAndSuggest");
        Map<String, JSONObject> byId = array.stream()
                .map(JSONObject.class::cast)
                .collect(Collectors.toMap(item -> item.getString("patientConclusionId"), Function.identity()));

        assertEquals(Integer.valueOf(1), byId.get("1").getInteger("healthProblemType"));
        assertEquals(Integer.valueOf(3), byId.get("2").getInteger("healthProblemType"));
        assertEquals(Integer.valueOf(2), byId.get("3").getInteger("healthProblemType"));
    }

    @Test
    public void healthProblemTypeNormalizer_mapsToThreeValues() {
        assertEquals(Integer.valueOf(1), HealthProblemTypeNormalizer.normalize(1));
        assertEquals(Integer.valueOf(2), HealthProblemTypeNormalizer.normalize(2));
        assertEquals(Integer.valueOf(3), HealthProblemTypeNormalizer.normalize(3));
        assertEquals(Integer.valueOf(3), HealthProblemTypeNormalizer.normalize(4));
        assertEquals(Integer.valueOf(2), HealthProblemTypeNormalizer.normalize(null));
        assertEquals(Integer.valueOf(2), HealthProblemTypeNormalizer.normalize(9));
    }

    /**
     * 测试接口 patientConclusions：直接返回实体，应能查到 isMerge=2 的结论。
     */
    @Test
    @SuppressWarnings("unchecked")
    public void shouldReturnMergedConclusionsInPatientConclusions() {
        VocaPatient patient = new VocaPatient();
        patient.setIdPatient(ID_PATIENT);
        when(vocapatientMapper.selectOneByExample(any(Example.class))).thenReturn(patient);
        when(vocapatientconclusionMapper.selectByExample(any(Example.class)))
                .thenReturn(Lists.newArrayList(
                        conclusion(1, 0, null, "1", 1, 0, "未合并依据", 1),
                        conclusion(2, 1, null, "2", 2, 1, "合并依据", 2),
                        conclusion(3, 2, 2, "3", 3, 0, "子结论依据", 3)));

        ApiResponse response = examDataService.patientConclusions("TJ001");
        List<Vocapatientconclusion> data = (List<Vocapatientconclusion>) response.getData();
        assertEquals(3, data.size());
        assertTrue("应包含被合并结论", data.stream().anyMatch(item -> Objects.equals(item.getIsMerge(), 2)));
    }

    /**
     * 测试接口 pullConclusionsParam：应能映射 isMerge=2 的结论及 4 个新字段。
     */
    @Test
    public void shouldMapMergedConclusionFieldsInPullConclusionsParam() {
        VocaPatient patient = new VocaPatient();
        patient.setIdPatient(ID_PATIENT);
        Vocapatientconclusion normal = conclusion(1, 0, null, "1", 1, 0, "未合并依据", 1);
        normal.setHealthProblemType(1);
        Vocapatientconclusion mergeParent = conclusion(2, 1, null, "2", 2, 1, "合并依据", 2);
        mergeParent.setHealthProblemType(2);
        Vocapatientconclusion mergedChild = conclusion(3, 2, 2, "3", 3, 0, "子结论依据", 3);
        mergedChild.setHealthProblemType(4);
        when(vocapatientMapper.selectOneByExample(any(Example.class))).thenReturn(patient);
        when(vocapatientconclusionMapper.selectByExample(any(Example.class)))
                .thenReturn(Lists.newArrayList(normal, mergeParent, mergedChild));

        ApiResponse response = examDataService.pullConclusionsParam("TJ001");
        ReportPushParam param = (ReportPushParam) response.getData();
        assertEquals(3, param.getConclusionAndSuggest().size());

        ConclusionAndSuggestParam childDto = param.getConclusionAndSuggest().stream()
                .filter(item -> "3".equals(item.getPatientConclusionId()))
                .findFirst().orElse(null);
        assertNotNull(childDto);
        assertEquals(Integer.valueOf(3), childDto.getSubDisplayOrder());
        assertEquals(Integer.valueOf(0), childDto.getSubIsMaster());
        assertEquals("子结论依据", childDto.getConclusionMergeBasis());
        assertEquals(Integer.valueOf(3), childDto.getAddType());
        assertEquals(Integer.valueOf(3), childDto.getHealthProblemType());
    }
}
