package com.hjk.init.hems.hemsinterface.util;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 东华字典身份键工具。
 *
 * <p>背景：报文里的编码（InterfaceCode1，如 {@code 52884404||10||1}）第一段是「本次申请单号」，
 * 跨报告不稳定；收费项名称又是 HIS 动态拼接的组合名。因此字典身份不能靠编码、也不能靠组合名，
 * 只能用「规范化后的名称」和「明细名称集合」来算。</p>
 *
 * <p>规则：</p>
 * <ul>
 *   <li>{@link #normalizeName(String)}：去掉首部 {@code ★} / {@code *} 标记、压缩空白，不动名称主体；
 *       历史数据里同时存在 {@code ★*总胆红素} 和 {@code *总胆红素}，必须归一到同一个键。</li>
 *   <li>{@link #detailKey(List)}：明细名称集合的 MD5（排序 + 去重后再算），代表"一个收费项组合"。 </li>
 *   <li>{@link #splitByEnglishComma(String)}：组合名只按英文逗号切分，顿号/中文逗号不作为分隔符
 *       （避免把「钾、钠、氯、钙、二氧化碳结合力」拆散）。</li>
 * </ul>
 */
public final class DonghuaDictKeyUtil {

    private DonghuaDictKeyUtil() {
    }

    /**
     * 规范化名称：去首部 ★ / * / 空白，压缩连续空白。
     * <p>例：{@code "★*总胆红素"} / {@code "*总胆红素"} → {@code "总胆红素"}</p>
     */
    public static String normalizeName(String name) {
        if (StrUtil.isBlank(name)) {
            return "";
        }
        String s = name.trim();
        s = s.replaceAll("^[\\u2605*\\s]+", "");
        s = s.replaceAll("\\s+", " ");
        return s.trim();
    }

    /**
     * 明细集合身份键：排序 + 去重后的规范化名称拼接后取 MD5。
     * <p>顺序不同、但因为成员相同 → 同一个 key；成员增减 → key 变化。</p>
     */
    public static String detailKey(List<String> detailNames) {
        Set<String> set = new LinkedHashSet<>();
        if (detailNames != null) {
            for (String name : detailNames) {
                String n = normalizeName(name);
                if (StrUtil.isNotBlank(n)) {
                    set.add(n);
                }
            }
        }
        List<String> sorted = new ArrayList<>(set);
        Collections.sort(sorted);
        return DigestUtil.md5Hex(String.join("|", sorted));
    }

    /**
     * 只按英文逗号拆分组合名，逐段 trim 并去空。
     * <p>顿号（、）、中文逗号（，）、分号等一律不拆。</p>
     */
    public static List<String> splitByEnglishComma(String rawFeeName) {
        List<String> parts = new ArrayList<>();
        if (StrUtil.isBlank(rawFeeName)) {
            return parts;
        }
        for (String seg : rawFeeName.split(",", -1)) {
            String s = seg.trim();
            if (StrUtil.isNotBlank(s)) {
                parts.add(s);
            }
        }
        return parts;
    }

    /**
     * 是否需要拆分：**只看组合名**能否按英文逗号切出 2 段及以上。
     *
     * <p>注意：不能拿"明细数 &gt; 1"当条件——「口腔科」「眼科」「血常规（大五分类）」这类
     * 单一收费项本来就有多个检查项，它们不需要拆分，也不应该调模型。
     * 报文实测：24 个收费项里只有 2 个是真正的组合名。</p>
     */
    public static boolean needSplit(String rawFeeName) {
        return splitByEnglishComma(rawFeeName).size() >= 2;
    }
}
