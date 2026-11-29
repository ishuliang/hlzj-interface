package com.hjk.init.hems.hemsinterface.service.tianfangda;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.google.common.collect.Lists;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.QualityControlDataParam;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.ReportPushParam;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 天方达推送结论接口「质控数据」节点测试：
 * 校验 qualityControlData 节点的字段映射与序列化结果（与生产推送使用同一序列化配置）。
 */
public class TianfangdaQualityControlDataTest {

    /**
     * 与生产推送一致的序列化方式（ReportDataServiceImpl / ExamDataServiceImpl）
     */
    private String serialize(ReportPushParam param) {
        return JSON.toJSONString(param, SerializerFeature.WriteMapNullValue,
                SerializerFeature.WriteNullStringAsEmpty);
    }

    /**
     * 无质控数据时必须输出空数组，保证第三方节点结构稳定
     */
    @Test
    public void shouldSerializeEmptyArrayWhenNoQualityControlData() {
        ReportPushParam param = new ReportPushParam();
        param.setPatientCode("P0001");
        param.setQualityControlData(Lists.newArrayList());

        String json = serialize(param);
        assertTrue("推送报文中应包含 qualityControlData 节点", json.contains("\"qualityControlData\""));
        JSONObject jsonObject = JSON.parseObject(json);
        JSONArray array = jsonObject.getJSONArray("qualityControlData");
        assertTrue("无数据时 qualityControlData 应为空数组", array.isEmpty());
    }

    /**
     * 有质控数据时字段名与值需与表 VocaPatientCheckDepartConflict 一一对应
     */
    @Test
    public void shouldSerializeAllQualityControlFields() {
        QualityControlDataParam data = new QualityControlDataParam();
        data.setIdPatientDepartConflict(1001);
        data.setIdPatient(2002);
        data.setIdDepart("TSD001");
        data.setDepartName("内科");
        data.setConflictType("T01");
        data.setConflictTypeName("科室小结缺失");
        data.setConflictContent("内科小结为空但存在异常结论");
        data.setConflictExamItem("血压");
        data.setConflictSummary("血压 150/95mmHg");
        data.setExamItemName("血压测量");
        // idFeeItem 为三方收费项编码（由 ConflictData 第一个非空 idFeeItem 转换而来）
        data.setIdFeeItem("TFC001");
        data.setConfidenceScore(95);
        data.setOperateTime("2026-02-28 10:00:00");

        ReportPushParam param = new ReportPushParam();
        param.setPatientCode("P0001");
        param.setQualityControlData(Lists.newArrayList(data));

        JSONObject node = JSON.parseObject(serialize(param))
                .getJSONArray("qualityControlData").getJSONObject(0);

        assertEquals(Integer.valueOf(1001), node.getInteger("idPatientDepartConflict"));
        assertEquals(Integer.valueOf(2002), node.getInteger("idPatient"));
        assertEquals("TSD001", node.getString("idDepart"));
        assertEquals("内科", node.getString("departName"));
        assertEquals("T01", node.getString("conflictType"));
        assertEquals("科室小结缺失", node.getString("conflictTypeName"));
        assertEquals("内科小结为空但存在异常结论", node.getString("conflictContent"));
        assertEquals("血压", node.getString("conflictExamItem"));
        assertEquals("血压 150/95mmHg", node.getString("conflictSummary"));
        assertEquals("血压测量", node.getString("examItemName"));
        assertEquals(Integer.valueOf(95), node.getInteger("confidenceScore"));
        assertEquals("2026-02-28 10:00:00", node.getString("operateTime"));

        // idDepart/idFeeItem 均为三方编码
        assertEquals("TSD001", node.getString("idDepart"));
        assertEquals("TFC001", node.getString("idFeeItem"));

        // 推送字段总数固定为 13 个
        assertEquals(13, node.size());

        // ruleKey 与 conflictData 两个字段不再推送
        assertFalse("ruleKey 不应推送", node.containsKey("ruleKey"));
        assertFalse("conflictData 不应推送", node.containsKey("conflictData"));
    }

    /**
     * 质控数据节点挂载在推送报文顶层，不影响既有节点
     */
    @Test
    public void shouldKeepExistingNodesAlongsideQualityControlData() {
        ReportPushParam param = new ReportPushParam();
        param.setPatientCode("P0001");
        param.setState("3");
        param.setQualityControlData(Lists.newArrayList());

        JSONObject jsonObject = JSON.parseObject(serialize(param));
        assertEquals("P0001", jsonObject.getString("patientCode"));
        assertEquals("3", jsonObject.getString("state"));
        assertTrue(jsonObject.containsKey("conclusionAndSuggest"));
        assertTrue(jsonObject.containsKey("qualityControlData"));
    }

    /**
     * 质控数据列表不为 null，避免第三方解析空值异常
     */
    @Test
    public void shouldReturnNonNullListFromEntityMappingFields() {
        List<QualityControlDataParam> dataList = Lists.newArrayList();
        ReportPushParam param = new ReportPushParam();
        param.setQualityControlData(dataList);
        JSONArray array = JSON.parseObject(serialize(param)).getJSONArray("qualityControlData");
        assertTrue(array != null && array.isEmpty());
    }
}
