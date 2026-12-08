package com.hjk.init.hems.hemsinterface.service.donghua;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.hjk.init.hems.hemsinterface.domain.bo.DeptInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ExamItemInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.FeeItemInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.PatientInfoRequest;
import org.junit.Assert;
import org.junit.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * DonghuaRp001Converter 单元测试：基于现场 RP001 报文（裁剪样例）
 * 校验：主体字段、科室/收费项/检查项三级组装、科室小结去重拼接、异常标识↑↓、PACS 取值规则、结论映射
 */
public class DonghuaRp001ConverterTest {

    private final DonghuaRp001Converter converter = new DonghuaRp001Converter();

    private JSONObject sample() throws Exception {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("donghua/rp001_sample.json")) {
            Assert.assertNotNull("测试样例缺失", in);
            java.util.Scanner scanner = new java.util.Scanner(in, StandardCharsets.UTF_8.name()).useDelimiter("\\A");
            return JSON.parseObject(scanner.hasNext() ? scanner.next() : "{}");
        }
    }

    @Test
    public void shouldConvertTopLevelFields() throws Exception {
        PatientInfoRequest p = converter.convert(sample());
        Assert.assertNotNull(p);
        Assert.assertEquals("1100096467", p.getPatientCode());
        Assert.assertEquals("谢允军", p.getPatientName());
        Assert.assertEquals("1", p.getGender());                 // 男 → 1
        Assert.assertEquals("56", p.getAge());
        Assert.assertEquals("370802196903083933", p.getIdCard());
        Assert.assertEquals("13805370891", p.getPhone());
        Assert.assertNotNull(p.getOrgInfo());
        Assert.assertNull("company=个人 时不设置机构名", p.getOrgInfo().getOrgName());
        Assert.assertEquals("2025-12-30", p.getCheckFinishTime());
        Assert.assertEquals("0110044584", p.getUniquePatientNumber()); // regNo → 三方唯一体检号
        Assert.assertNotNull(p.getConclusionAndSuggest());
        Assert.assertEquals(2, p.getConclusionAndSuggest().size());
        Assert.assertEquals("【血压偏高】", p.getConclusionAndSuggest().get(0).getConclusionName());
    }

    @Test
    public void shouldMapCompanyToOrgInfoWhenNotPersonal() throws Exception {
        JSONObject json = sample();
        json.put("company", "某某科技有限公司");
        PatientInfoRequest p = converter.convert(json);
        Assert.assertNotNull(p.getOrgInfo());
        Assert.assertEquals("某某科技有限公司", p.getOrgInfo().getOrgName());
    }

    @Test
    public void shouldGroupDeptFeeItemAndDedupDeptSummary() throws Exception {
        PatientInfoRequest p = converter.convert(sample());
        List<DeptInfoRequest> depts = p.getDeptInfos();
        Assert.assertEquals("科室数(stationCode 去重后)", 2, depts.size());

        DeptInfoRequest dept200 = depts.get(0);
        Assert.assertEquals("200", dept200.getDeptId());
        Assert.assertEquals("检验", dept200.getDeptName());
        Assert.assertEquals("LIS", dept200.getDepartType());      // RF_LIS → LIS
        Assert.assertEquals(2, dept200.getFeeItemInfos().size()); // itemId 分组：8、9

        // 科室小结 = 各收费项小结去重拼接：两个"未见异常"只保留一个
        String summary = dept200.getSummary();
        Assert.assertNotNull(summary);
        Assert.assertEquals("未见异常\n★*血糖:8.93 mmol/L", summary); // 去重后"未见异常"仅一次
        Assert.assertEquals(1, countOccurrences(summary, "未见异常"));
    }

    @Test
    public void shouldMapAbnormalTipToArrowAndPacsValue() throws Exception {
        PatientInfoRequest p = converter.convert(sample());
        List<DeptInfoRequest> depts = p.getDeptInfos();

        DeptInfoRequest dept200 = depts.get(0);
        List<ExamItemInfoRequest> items = dept200.getFeeItemInfos().get(0).getExamItemInfos();
        Assert.assertEquals("N → 空", null, items.get(0).getExamItemLisTag());
        Assert.assertEquals("H → ↑", "↑", items.get(1).getExamItemLisTag());
        Assert.assertEquals("L → ↓", "↓", items.get(2).getExamItemLisTag());
        Assert.assertEquals("非PACS 取 itemResult", "48.2", items.get(1).getExamItemValue());

        DeptInfoRequest dept402 = depts.get(1);
        Assert.assertEquals("402", dept402.getDeptId());
        Assert.assertEquals("dept.picture", dept402.getDepartType()); // RF_RIS → PACS
        ExamItemInfoRequest pacsItem = dept402.getFeeItemInfos().get(0).getExamItemInfos().get(0);
        Assert.assertTrue("PACS 取 ZDYJ", pacsItem.getExamItemValue().contains("窦性心律"));
        Assert.assertTrue("JCSJ → 影像描述", pacsItem.getExamItemView().contains("室性早搏"));
        Assert.assertEquals(1, pacsItem.getExamItemCheckUrls().size());
        Assert.assertTrue(pacsItem.getExamItemCheckUrls().get(0).getExamCheckFileUrl().endsWith(".PDF"));
    }

    private int countOccurrences(String text, String sub) {
        int count = 0, idx = 0;
        while ((idx = text.indexOf(sub, idx)) >= 0) {
            count++;
            idx += sub.length();
        }
        return count;
    }

    /** 入参格式：新约定为无外层嵌套（报文本身即 ResultList），兼容包装格式 */
    @Test
    public void shouldResolveFlatAndWrappedPayload() throws Exception {
        JSONObject flat = sample();
        Assert.assertNull("扁平报文不含 ResultList 键", flat.get("ResultList"));
        Assert.assertNotNull("扁平报文可直接作为数据对象", DonghuaRp001Converter.resolveResultList(flat));

        JSONObject wrapped = new JSONObject();
        wrapped.put("ResultCode", "0");
        wrapped.put("ResultDesc", "成功");
        wrapped.put("ResultList", flat);
        Assert.assertSame("包装报文取 ResultList", flat, DonghuaRp001Converter.resolveResultList(wrapped));

        JSONObject arrayWrapper = new JSONObject();
        arrayWrapper.put("ResultList", new JSONArray());
        Assert.assertNull("ResultList 为数组时不支持", DonghuaRp001Converter.resolveResultList(arrayWrapper));
        Assert.assertNull(DonghuaRp001Converter.resolveResultList(null));
    }
}
