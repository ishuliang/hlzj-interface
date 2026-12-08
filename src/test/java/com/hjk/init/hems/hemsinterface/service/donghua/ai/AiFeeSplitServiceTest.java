package com.hjk.init.hems.hemsinterface.service.donghua.ai;

import com.hjk.init.hems.hemsinterface.util.DonghuaDictKeyUtil;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;

/**
 * 拆分结果解析与校验单测（不依赖 Spring 上下文，只测包内方法）。
 */
public class AiFeeSplitServiceTest {

    private final AiFeeSplitService service = new AiFeeSplitService();

    private static List<String> details() {
        return new ArrayList<>(Arrays.asList("★*总蛋白", "★*白蛋白", "★*总胆红素", "★*血糖"));
    }

    @Test
    public void parseAndValidate_正常JSON通过() {
        String content = "{\"feeItems\":[{\"name\":\"肝功\",\"items\":[\"★*总蛋白\",\"★*白蛋白\"]},"
                + "{\"name\":\"胆红素\",\"items\":[\"★*总胆红素\"]},"
                + "{\"name\":\"血糖\",\"items\":[\"★*血糖\"]}],\"unassigned\":[]}";
        FeeSplitResult r = service.parseContent(content, details());
        assertNotNull(r);
        assertNull(service.validate(r, details()));
        assertEquals(3, r.getAtoms().size());
    }

    @Test
    public void parseAndValidate_漏项被判不通过() {
        String content = "{\"feeItems\":[{\"name\":\"肝功\",\"items\":[\"★*总蛋白\"]}],\"unassigned\":[]}";
        FeeSplitResult r = service.parseContent(content, details());
        String reason = service.validate(r, details());
        assertNotNull(reason);
        assertTrue(reason, reason.contains("遗漏"));
    }

    @Test
    public void parseAndValidate_虚构明细被判不通过() {
        String content = "{\"feeItems\":[{\"name\":\"肝功\",\"items\":[\"★*总蛋白\",\"★*白蛋白\",\"★*总胆红素\",\"★*血糖\",\"★*不存在的项目\"]}],\"unassigned\":[]}";
        FeeSplitResult r = service.parseContent(content, details());
        String reason = service.validate(r, details());
        assertNotNull(reason);
        assertTrue(reason, reason.contains("未提供"));
    }

    @Test
    public void parseAndValidate_多归属合法且主归属唯一() {
        // 血糖同时属于肾功与血糖（合管项目）
        String content = "{\"feeItems\":[{\"name\":\"肾功\",\"items\":[\"★*血糖\",\"★*总蛋白\",\"★*白蛋白\",\"★*总胆红素\"]},"
                + "{\"name\":\"血糖\",\"items\":[\"★*血糖\"]}],\"unassigned\":[]}";
        FeeSplitResult r = service.parseContent(content, details());
        assertNull(service.validate(r, details()));
        assertEquals(4, r.allDetailNames().size()); // 去重后仍是 4 个不同明细

        // 主归属：血糖第一次出现在「肾功」
        assertEquals("肾功", r.primaryAtomName("★*血糖"));
        assertTrue(r.isPrimary("★*血糖"));
        // 归一后同样的名字也能判主归属
        assertEquals("肾功", r.primaryAtomName("*血糖"));

        // 多归属率 = (5 - 4) / 4 = 0.25
        assertEquals(0, r.getMultiAssignRate().compareTo(new java.math.BigDecimal("0.2500")));
    }

    @Test
    public void parseContent_容忍代码块包裹与噪声() {
        String content = "好的，结果如下：\n```json\n{\"feeItems\":[{\"name\":\"肝功\",\"items\":[\"★*总蛋白\",\"★*白蛋白\",\"★*总胆红素\",\"★*血糖\"]}],\"unassigned\":[]}\n```";
        FeeSplitResult r = service.parseContent(content, details());
        assertNotNull(r);
        assertNull(service.validate(r, details()));
    }

    @Test
    public void parseContent_unassigned非空时判为不合法() {
        // 业务要求：必须全部归类，不允许 unassigned
        String content = "{\"feeItems\":[{\"name\":\"肝功\",\"items\":[\"★*总蛋白\",\"★*白蛋白\"]}],"
                + "\"unassigned\":[\"★*总胆红素\",\"★*血糖\"]}";
        FeeSplitResult r = service.parseContent(content, details());
        assertNotNull(r);
        assertTrue(r.hasUnassigned());
        String reason = service.validate(r, details());
        assertNotNull(reason);
        assertTrue(reason, reason.contains("未归类"));
        // 不再生成「未分类」原子项
        assertFalse(r.getAtoms().stream().anyMatch(a -> "未分类".equals(a.getName())));
    }

    @Test
    public void parseContent_unassigned为空时通过() {
        String content = "{\"feeItems\":[{\"name\":\"肝功\",\"items\":[\"★*总蛋白\",\"★*白蛋白\",\"★*总胆红素\",\"★*血糖\"]}],"
                + "\"unassigned\":[]}";
        FeeSplitResult r = service.parseContent(content, details());
        assertNotNull(r);
        assertFalse(r.hasUnassigned());
        assertNull(service.validate(r, details()));
    }

    @Test
    public void sanitizeForInput_历史未分类结果按未命中重新生成() {
        FeeSplitResult cached = new FeeSplitResult();
        cached.setAtoms(new ArrayList<>(java.util.Collections.singletonList(
                new FeeSplitAtom("未分类", new ArrayList<>(Arrays.asList("★*总蛋白", "★*白蛋白", "★*总胆红素", "★*血糖")), 0))));
        assertNull(service.sanitizeForInput(cached, details(), "测试"));
    }

    @Test
    public void extractJsonFromText_能从思考文本里救回答案() {
        String thinking = "Thinking Process:\n1. 分析请求\n2. 输出：{\"feeItems\":[{\"name\":\"肝功\",\"items\":[\"★*总蛋白\"]}],\"unassigned\":[]} 完成";
        String json = AiFeeSplitClient.extractJsonFromText(thinking);
        assertNotNull(json);
        assertTrue(json.contains("feeItems"));
        FeeSplitResult r = service.parseContent(json, java.util.Collections.singletonList("★*总蛋白"));
        assertNotNull(r);
        assertNull(service.validate(r, java.util.Collections.singletonList("★*总蛋白")));

        // 无 JSON 时返回 null
        assertNull(AiFeeSplitClient.extractJsonFromText("纯思考，没有结论"));
        assertNull(AiFeeSplitClient.extractJsonFromText(null));
    }

    @Test
    public void validate_缺少分组时判不合法() {
        // 组合名拆出 3 个分组，但模型只输出了 2 个（把「钙+镁+磷」并进了电解质）
        List<String> groups = Arrays.asList("肝功", "胆红素", "钙+镁+磷");
        String content = "{\"feeItems\":[{\"name\":\"肝功\",\"items\":[\"★*总蛋白\",\"★*白蛋白\",\"★*总胆红素\",\"★*血糖\"]}],\"unassigned\":[]}";
        FeeSplitResult r = service.parseContent(content, details());
        String reason = service.validate(r, details(), groups);
        assertNotNull(reason);
        assertTrue(reason, reason.contains("缺少分组"));
        assertTrue(reason, reason.contains("钙+镁+磷"));
    }

    @Test
    public void validate_出现分组清单外的原子项时判不合法() {
        List<String> groups = Arrays.asList("肝功", "胆红素", "血糖");
        String content = "{\"feeItems\":[{\"name\":\"肝功\",\"items\":[\"★*总蛋白\",\"★*白蛋白\"]},"
                + "{\"name\":\"胆红素\",\"items\":[\"★*总胆红素\"]},"
                + "{\"name\":\"血糖\",\"items\":[\"★*血糖\"]},"
                + "{\"name\":\"随便编的项目\",\"items\":[\"★*血糖\"]}],\"unassigned\":[]}";
        FeeSplitResult r = service.parseContent(content, details());
        String reason = service.validate(r, details(), groups);
        assertNotNull(reason);
        assertTrue(reason, reason.contains("分组清单之外"));
    }

    @Test
    public void validate_分组齐全且明细全覆盖时通过() {
        List<String> groups = Arrays.asList("肝功", "胆红素", "血糖");
        String content = "{\"feeItems\":[{\"name\":\"肝功\",\"items\":[\"★*总蛋白\",\"★*白蛋白\"]},"
                + "{\"name\":\"胆红素\",\"items\":[\"★*总胆红素\"]},"
                + "{\"name\":\"血糖\",\"items\":[\"★*血糖\"]}],\"unassigned\":[]}";
        FeeSplitResult r = service.parseContent(content, details());
        assertNull(service.validate(r, details(), groups));
    }

    @Test
    public void validate_分组没有分配到明细时判不合法() {
        List<String> groups = Arrays.asList("肝功", "胆红素", "血糖");
        String content = "{\"feeItems\":[{\"name\":\"肝功\",\"items\":[\"★*总蛋白\",\"★*白蛋白\",\"★*总胆红素\",\"★*血糖\"]},"
                + "{\"name\":\"胆红素\",\"items\":[]},"
                + "{\"name\":\"血糖\",\"items\":[]}],\"unassigned\":[]}";
        FeeSplitResult r = service.parseContent(content, details());
        String reason = service.validate(r, details(), groups);
        assertNotNull(reason);
    }

    @Test
    public void sanitizeForInput_缓存少明细时按未命中处理() {
        // 缓存里只有 3 项，本次输入 4 项 → 必须判未命中（要重新生成）
        FeeSplitResult cached = new FeeSplitResult();
        cached.setAtoms(new ArrayList<>(java.util.Collections.singletonList(
                new FeeSplitAtom("肝功", new ArrayList<>(Arrays.asList("★*总蛋白", "★*白蛋白", "★*总胆红素")), 0))));
        assertNull(service.sanitizeForInput(cached, details(), "测试"));
    }

    @Test
    public void sanitizeForInput_缓存多明细时裁剪掉多余的() {
        // 缓存里多了一项「★*不存在的项目」，其余覆盖本次 4 项 → 保留并丢弃多余
        FeeSplitResult cached = new FeeSplitResult();
        cached.setAtoms(new ArrayList<>(Arrays.asList(
                new FeeSplitAtom("肝功", new ArrayList<>(Arrays.asList("★*总蛋白", "★*白蛋白", "★*不存在的项目")), 0),
                new FeeSplitAtom("胆红素", new ArrayList<>(Arrays.asList("★*总胆红素")), 1),
                new FeeSplitAtom("血糖", new ArrayList<>(Arrays.asList("★*血糖", "★*多余的项")), 2))));
        FeeSplitResult r = service.sanitizeForInput(cached, details(), "测试");
        assertNotNull(r);
        // 多余明细被剔除
        assertFalse(r.allDetailNames().contains("★*不存在的项目"));
        assertFalse(r.allDetailNames().contains("★*多余的项"));
        // 实际明细一个不少
        assertEquals(4, r.allDetailNames().size());
        // 明细数按本次实际条数
        assertEquals(4, r.getDetailCount());
    }

    @Test
    public void sanitizeForInput_原子项内重复明细去重() {
        FeeSplitResult cached = new FeeSplitResult();
        cached.setAtoms(new ArrayList<>(java.util.Collections.singletonList(
                new FeeSplitAtom("肝功", new ArrayList<>(Arrays.asList(
                        "★*总蛋白", "★*总蛋白", "★*白蛋白", "★*总胆红素", "★*血糖")), 0))));
        FeeSplitResult r = service.sanitizeForInput(cached, details(), "测试");
        assertNotNull(r);
        assertEquals(4, r.allDetailNames().size());
        assertEquals(4, r.getAtoms().get(0).getItems().size());
    }

    @Test
    public void sanitizeForInput_完全匹配时原样通过() {
        FeeSplitResult cached = new FeeSplitResult();
        cached.setAtoms(new ArrayList<>(Arrays.asList(
                new FeeSplitAtom("肝功", new ArrayList<>(Arrays.asList("★*总蛋白", "★*白蛋白")), 0),
                new FeeSplitAtom("胆红素", new ArrayList<>(Arrays.asList("★*总胆红素")), 1),
                new FeeSplitAtom("血糖", new ArrayList<>(Arrays.asList("★*血糖")), 2))));
        FeeSplitResult r = service.sanitizeForInput(cached, details(), "测试");
        assertNotNull(r);
        assertEquals(3, r.getAtoms().size());
        assertEquals(4, r.allDetailNames().size());
    }

    @Test
    public void getSplit_单一项目直通不依赖外部组件() {
        FeeSplitResult r = service.getSplit(1, "检验", "血常规", Collections.singletonList("★*白细胞"));
        assertEquals("rule", r.getSource());
        assertEquals(1, r.getAtoms().size());
        assertEquals("血常规", r.getAtoms().get(0).getName());
        assertEquals(DonghuaDictKeyUtil.detailKey(Collections.singletonList("★*白细胞")), r.getDetailKey());
    }
}
