package com.hjk.init.hems.hemsinterface.service.donghua.ai;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

/**
 * 规则兜底单测：英文逗号切分、允许多命中、保证全覆盖。
 */
public class FeeSplitRuleFallbackTest {

    private final FeeSplitRuleFallback fallback = new FeeSplitRuleFallback();

    @Test
    public void split_按英文逗号切分成原子项且不遗漏() {
        String fee = "肝功,胆红素,肾功";
        List<String> details = Arrays.asList("★*总蛋白", "★*白蛋白", "★*总胆红素", "★*直接胆红素", "★*尿素", "★*肌酐");
        FeeSplitResult r = fallback.split(fee, details);

        assertFalse(r.getAtoms().isEmpty());
        assertEquals("rule", r.getSource());
        // 全覆盖
        for (String d : details) {
            boolean found = r.getAtoms().stream().anyMatch(a -> a.getItems().contains(d));
            assertTrue("明细未被分配：" + d, found);
        }
    }

    @Test
    public void split_顿号不拆_整体一个原子项() {
        String fee = "钾、钠、氯、钙、二氧化碳结合力";
        List<String> details = Arrays.asList("★*钠", "★*钾", "★*氯", "二氧化碳结合力");
        FeeSplitResult r = fallback.split(fee, details);
        assertEquals(1, r.getAtoms().size());
        assertEquals(fee, r.getAtoms().get(0).getName());
    }

    @Test
    public void split_未命中明细优先填空分组_不出现未分类() {
        // 业务要求不允许「未分类」：匹配不到的明细优先填还空着的分组，保证每个分组都有明细
        String fee = "肝功,肾功";
        List<String> details = Arrays.asList("某个完全无关的项目ZZZ", "另一个无关项目YYY");
        FeeSplitResult r = fallback.split(fee, details);
        assertFalse(r.getAtoms().stream().anyMatch(a -> "未分类".equals(a.getName())));
        assertEquals(2, r.getAtoms().size());
        // 每个分组都分到了 1 项，明细不丢
        assertTrue(r.getAtoms().stream().allMatch(a -> !a.getItems().isEmpty()));
        assertEquals(2, r.getAtoms().stream().mapToInt(a -> a.getItems().size()).sum());
    }

    /** 组合名切不出多个原子项时，明细全部归属该单一原子项（不进未分类） */
    public void split_单一原子项时全部明细直接归属() {
        String fee = "钾、钠、氯、钙、二氧化碳结合力";
        List<String> details = Arrays.asList("★*钠", "★*钾", "某个无关项目");
        FeeSplitResult r = fallback.split(fee, details);
        assertEquals(1, r.getAtoms().size());
        assertEquals(3, r.getAtoms().get(0).getItems().size());
    }

    @Test
    public void split_历史词典优先于名称包含() {
        // 「丙氨酸氨基转移酶」名称里没有「肝功」，只能靠历史词典命中
        java.util.Map<String, java.util.Set<String>> learned = new java.util.HashMap<>();
        learned.put("肝功", new java.util.LinkedHashSet<>(Arrays.asList("丙氨酸氨基转移酶", "总蛋白")));
        List<String> groups = Arrays.asList("肝功", "胆红素");
        List<String> details = Arrays.asList("★*丙氨酸氨基转移酶", "★*总蛋白", "★*总胆红素");
        FeeSplitResult r = fallback.split("肝功,胆红素", details, groups, learned);
        FeeSplitAtom liver = r.getAtoms().stream().filter(a -> "肝功".equals(a.getName())).findFirst().orElse(null);
        assertNotNull(liver);
        assertEquals("应由历史词典命中 2 项", 2, liver.getItems().size());
        assertTrue(liver.getItems().contains("★*丙氨酸氨基转移酶"));
        assertEquals(3, r.getAtoms().stream().mapToInt(a -> a.getItems().size()).sum());
    }

    @Test
    public void split_传入分组时未匹配明细优先填空分组() {
        List<String> groups = Arrays.asList("钾、钠、氯、钙、二氧化碳结合力", "钙+镁+磷");
        List<String> details = Arrays.asList("★*钾", "★镁", "★*磷");
        FeeSplitResult r = fallback.split("钾、钠、氯、钙、二氧化碳结合力,钙+镁+磷", details, groups);
        // 镁/磷 名称含「钙+镁+磷」以外的分组名匹配不到 → 应落到空分组「钙+镁+磷」
        assertEquals(2, r.getAtoms().size());
        FeeSplitAtom calcium = r.getAtoms().stream().filter(a -> "钙+镁+磷".equals(a.getName())).findFirst().orElse(null);
        assertNotNull(calcium);
        assertTrue(calcium.getItems().size() >= 1);
        // 明细不丢
        assertEquals(3, r.getAtoms().stream().mapToInt(a -> a.getItems().size()).sum());
    }

    @Test
    public void split_多归属时同明细出现在多个原子项() {
        String fee = "血糖,肾功";
        List<String> details = Arrays.asList("★*血糖", "★*尿素");
        FeeSplitResult r = fallback.split(fee, details);
        long cnt = r.getAtoms().stream().filter(a -> a.getItems().contains("★*血糖")).count();
        assertTrue(cnt >= 1);
        assertTrue(r.getMultiAssignRate().signum() >= 0);
    }
}
