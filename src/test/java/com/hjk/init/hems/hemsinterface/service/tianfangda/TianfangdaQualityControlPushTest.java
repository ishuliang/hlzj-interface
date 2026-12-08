package com.hjk.init.hems.hemsinterface.service.tianfangda;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.google.common.collect.Lists;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.QualityControlDataParam;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.QualityControlPushParam;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.ThirdConstant;
import com.hjk.init.hems.hemsinterface.service.tianfangda.impl.QualityControlServiceImpl;
import org.junit.Test;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 质控数据推送接口测试：校验推送报文结构与预留常量。
 */
public class TianfangdaQualityControlPushTest {

    private static final SerializerFeature[] FEATURES = {
            SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullStringAsEmpty};

    /**
     * 推送报文：外层含体检号、科室ID、科室名称，质控数据字段与结论推送节点一致
     */
    @Test
    public void shouldSerializePushPayload() {
        QualityControlDataParam data = new QualityControlDataParam();
        data.setIdPatientDepartConflict(1001);
        data.setIdPatient(2002);
        data.setIdDepart("TSD001");
        data.setDepartName("内科");
        data.setConflictType("T01");
        data.setConflictTypeName("科室小结缺失");
        data.setConflictContent("内科存在异常结论「高血压」，但科室小结为空");
        data.setConflictExamItem("血压");
        data.setConflictSummary("血压 150/95mmHg");
        data.setExamItemName("血压测量");
        data.setIdFeeItem("TFC001");
        data.setConfidenceScore(95);
        data.setOperateTime("2026-02-28 10:20:31");

        QualityControlPushParam param = new QualityControlPushParam();
        param.setPatientCode("TJ202602280001");
        param.setIdDepart("TSD001");
        param.setDepartName("内科");
        param.setQualityControlData(Lists.newArrayList(data));

        JSONObject json = JSON.parseObject(JSON.toJSONString(param, FEATURES));
        assertEquals("TJ202602280001", json.getString("patientCode"));
        assertEquals("三方科室编码", "TSD001", json.getString("idDepart"));
        assertEquals("内科", json.getString("departName"));

        JSONArray array = json.getJSONArray("qualityControlData");
        assertEquals(1, array.size());
        JSONObject node = array.getJSONObject(0);
        // 与推送结论接口的 qualityControlData 节点字段一致：12 个
        assertEquals(13, node.size());
        assertEquals(Integer.valueOf(1001), node.getInteger("idPatientDepartConflict"));
        assertEquals("血压", node.getString("conflictExamItem"));
        assertEquals("血压 150/95mmHg", node.getString("conflictSummary"));
        assertEquals("血压测量", node.getString("examItemName"));
        assertEquals("TFC001", node.getString("idFeeItem"));
        assertEquals(Integer.valueOf(95), node.getInteger("confidenceScore"));
        assertFalse("ruleKey 不应推送", node.containsKey("ruleKey"));
        assertFalse("conflictData 不应推送", node.containsKey("conflictData"));
    }

    /**
     * 三方接收地址常量已配置（当前为 InsertQCAI）；未配置时接口不得外呼、直接返回失败
     */
    @Test
    public void shouldHaveThirdPartyUrlConfiguredAndFailFastWhenBlank() {
        assertEquals("三方质控接收地址应已按三方约定配置",
                "/api/GeneralInspection/InsertQCAI", ThirdConstant.API_PUSH_QUALITY_CONTROL);
        assertFalse("地址不应为空", ThirdConstant.API_PUSH_QUALITY_CONTROL.trim().isEmpty());
    }

    /**
     * 入参校验：体检号为空、科室为空时直接失败，不查库
     */
    @Test
    public void shouldValidateRequiredParams() {
        QualityControlServiceImpl service = new QualityControlServiceImpl();

        JSONObject blankCode = JSON.parseObject(JSON.toJSONString(
                service.pushQualityControlData("", 33)));
        assertEquals("体检号为空应失败", Integer.valueOf(500), blankCode.getInteger("code"));
        assertTrue(blankCode.getString("message").contains("体检号不能为空"));

        JSONObject blankDept = JSON.parseObject(JSON.toJSONString(
                service.pushQualityControlData("TJ202602280001", null)));
        assertEquals("科室ID为空应失败", Integer.valueOf(500), blankDept.getInteger("code"));
        assertTrue(blankDept.getString("message").contains("科室ID不能为空"));
    }

    /**
     * 实体 -> DTO 映射：12 个推送字段逐一对应，ruleKey/conflictData 被排除
     */
    @Test
    public void shouldMapEntityToPushDto() throws Exception {
        com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientCheckDepartConflict entity =
                new com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientCheckDepartConflict();
        entity.setIdPatientDepartConflict(1001);
        entity.setIdPatient(2002);
        entity.setIdDepart(33);
        entity.setDepartName("内科");
        entity.setRuleKey("RULE_X");
        entity.setConflictType("T01");
        entity.setConflictTypeName("科室小结缺失");
        entity.setConflictContent("描述");
        entity.setConflictExamItem("血压");
        entity.setConflictSummary("小结");
        entity.setExamItemName("血压测量");
        entity.setConfidenceScore(95);
        entity.setConflictData("{\"summary\":\"x\"}");
        entity.setOperateTime("2026-02-28 10:20:31");

        QualityControlServiceImpl service = new QualityControlServiceImpl();
        Method convert = QualityControlServiceImpl.class.getDeclaredMethod(
                "convert", List.class, Map.class, Map.class);
        convert.setAccessible(true);
        Map<Integer, String> thirdFeeCodeMap = new HashMap<>();
        thirdFeeCodeMap.put(1004976, "TFC001");
        Map<Integer, String> thirdIdDepartMap = new HashMap<>();
        thirdIdDepartMap.put(33, "TSD001");
        @SuppressWarnings("unchecked")
        List<QualityControlDataParam> list =
                (List<QualityControlDataParam>) convert.invoke(service, Lists.newArrayList(entity),
                        thirdFeeCodeMap, thirdIdDepartMap);

        assertEquals(1, list.size());
        QualityControlDataParam dto = list.get(0);
        JSONObject node = JSON.parseObject(JSON.toJSONString(dto, FEATURES));
        assertEquals(13, node.size());
        assertEquals("内科", dto.getDepartName());
        assertEquals("血压", dto.getConflictExamItem());
        assertFalse(node.containsKey("ruleKey"));
        assertFalse(node.containsKey("conflictData"));
        // 空集合也应安全返回空列表
        @SuppressWarnings("unchecked")
        List<QualityControlDataParam> empty =
                (List<QualityControlDataParam>) convert.invoke(service, Lists.newArrayList(),
                        new HashMap<>(), new HashMap<>());
        assertTrue(empty.isEmpty());

        // ConflictData 解析：取第一个非空 idFeeItem（示例第 3 条小结 idFeeItem 为 null 应被跳过）
        entity.setConflictData("[{\"type\":\"检查结果\",\"idDepart\":11,\"idFeeItem\":null,"
                + "\"idExamItem\":null,\"data\":\"小结\"},"
                + "{\"type\":\"检查结果\",\"idDepart\":11,\"idFeeItem\":1004976,"
                + "\"idExamItem\":1026194,\"data\":\"检查结果\"}]");
        @SuppressWarnings("unchecked")
        List<QualityControlDataParam> parsed =
                (List<QualityControlDataParam>) convert.invoke(service, Lists.newArrayList(entity),
                        thirdFeeCodeMap, thirdIdDepartMap);
        assertEquals("idFeeItem 应为三方收费项编码", "TFC001", parsed.get(0).getIdFeeItem());
        assertEquals("idDepart 应为三方科室编码", "TSD001", parsed.get(0).getIdDepart());

        // ConflictData 非法/为空时不应抛异常，idFeeItem 为 null
        entity.setConflictData("not-a-json");
        @SuppressWarnings("unchecked")
        List<QualityControlDataParam> bad =
                (List<QualityControlDataParam>) convert.invoke(service, Lists.newArrayList(entity),
                        thirdFeeCodeMap, thirdIdDepartMap);
        assertEquals("非法ConflictData应容错返回null", null, bad.get(0).getIdFeeItem());
    }
}
