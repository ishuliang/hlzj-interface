package com.hjk.init.hems.hemsinterface.util;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;

/**
 * 字典身份键规则单测：名称规范化 / 明细集合指纹 / 英文逗号切分。
 */
public class DonghuaDictKeyUtilTest {

    @Test
    public void normalizeName_去掉星级标记与空白() {
        assertEquals("总胆红素", DonghuaDictKeyUtil.normalizeName("★*总胆红素"));
        assertEquals("总胆红素", DonghuaDictKeyUtil.normalizeName("*总胆红素"));
        assertEquals("总胆红素", DonghuaDictKeyUtil.normalizeName("  ★ * 总胆红素 "));
        assertEquals("", DonghuaDictKeyUtil.normalizeName(null));
        assertEquals("", DonghuaDictKeyUtil.normalizeName("  "));
    }

    @Test
    public void detailKey_顺序无关_成员敏感() {
        List<String> a = Arrays.asList("★*总蛋白", "★*白蛋白", "球蛋白");
        List<String> b = Arrays.asList("球蛋白", "★*白蛋白", "★*总蛋白");
        assertEquals(DonghuaDictKeyUtil.detailKey(a), DonghuaDictKeyUtil.detailKey(b));

        List<String> c = Arrays.asList("★*总蛋白", "★*白蛋白");
        assertNotEquals(DonghuaDictKeyUtil.detailKey(a), DonghuaDictKeyUtil.detailKey(c));

        // 标记不同但规范化后相同 → 同一个 key
        assertEquals(DonghuaDictKeyUtil.detailKey(Collections.singletonList("★*血糖")),
                DonghuaDictKeyUtil.detailKey(Collections.singletonList("*血糖")));
    }

    @Test
    public void splitByEnglishComma_只认英文逗号() {
        List<String> r = DonghuaDictKeyUtil.splitByEnglishComma("肝功,胆红素,肾功");
        assertEquals(3, r.size());
        assertEquals("肝功", r.get(0));

        // 顿号、中文逗号都不拆
        List<String> keep = DonghuaDictKeyUtil.splitByEnglishComma("钾、钠、氯、钙、二氧化碳结合力");
        assertEquals(1, keep.size());
        assertEquals("钾、钠、氯、钙、二氧化碳结合力", keep.get(0));

        assertEquals(1, DonghuaDictKeyUtil.splitByEnglishComma("胸部CT平扫（胸部薄层）（查体用）").size());
        assertEquals(2, DonghuaDictKeyUtil.splitByEnglishComma(" 血糖 , 肾功 ").size());
    }

    @Test
    public void needSplit_只按组合名判断_明细多少不影响() {
        // 单一收费项：即便明细很多也不拆、不调模型
        assertFalse(DonghuaDictKeyUtil.needSplit("血常规（大五分类）"));
        assertFalse(DonghuaDictKeyUtil.needSplit("口腔科"));
        assertFalse(DonghuaDictKeyUtil.needSplit("眼科"));
        assertFalse(DonghuaDictKeyUtil.needSplit("13碳尿素呼气试验"));
        assertFalse(DonghuaDictKeyUtil.needSplit("一般检查 腰围______cm 臀围______cm"));
        assertFalse(DonghuaDictKeyUtil.needSplit("钾、钠、氯、钙、二氧化碳结合力"));
        assertFalse(DonghuaDictKeyUtil.needSplit(null));
        // 真正的组合名才拆
        assertTrue(DonghuaDictKeyUtil.needSplit("肝功,胆红素"));
        assertTrue(DonghuaDictKeyUtil.needSplit("癌胚抗原CEA,甲胎蛋白AFP"));
        // 单个逗号但切不出两段（空段）→ 不拆
        assertFalse(DonghuaDictKeyUtil.needSplit("血常规,"));
    }
}
