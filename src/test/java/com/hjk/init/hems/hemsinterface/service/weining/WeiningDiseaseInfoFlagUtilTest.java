package com.hjk.init.hems.hemsinterface.service.weining;

import com.alibaba.fastjson.JSON;
import com.hjk.init.hems.hemsinterface.domain.bo.weining.DiseaseInfoParam;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class WeiningDiseaseInfoFlagUtilTest {

    @Test
    public void dangerValueTrueOnlyWhenFlagIsOne() {
        assertTrue(WeiningDiseaseInfoFlagUtil.dangerValue(1));
        assertFalse(WeiningDiseaseInfoFlagUtil.dangerValue(0));
        assertFalse(WeiningDiseaseInfoFlagUtil.dangerValue(null));
        assertFalse(WeiningDiseaseInfoFlagUtil.dangerValue(2));
    }

    @Test
    public void hepatitisbFromConclusionName() {
        assertTrue(WeiningDiseaseInfoFlagUtil.hepatitisb("乙肝表面抗原阳性"));
        assertFalse(WeiningDiseaseInfoFlagUtil.hepatitisb("脂肪肝"));
        assertFalse(WeiningDiseaseInfoFlagUtil.hepatitisb(null));
    }

    @Test
    public void diseaseInfoJsonIncludesDangerValueBoolean() {
        DiseaseInfoParam param = new DiseaseInfoParam();
        param.setDiseaseName("乙肝表面抗原阳性");
        param.setIsHepatitisb(WeiningDiseaseInfoFlagUtil.hepatitisb(param.getDiseaseName()));
        param.setDangerValue(WeiningDiseaseInfoFlagUtil.dangerValue(1));

        String json = JSON.toJSONString(param);
        assertTrue(json.contains("\"dangerValue\":true"));
        assertTrue(json.contains("\"isHepatitisb\":true"));
        assertEquals(Boolean.TRUE, JSON.parseObject(json).getBoolean("dangerValue"));
    }
}
