package com.hjk.init.hems.hemsinterface.service.donghua.ai;

import cn.hutool.core.util.StrUtil;
import com.hjk.init.hems.hemsinterface.util.DonghuaDictKeyUtil;
import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 一个「组合收费项」的拆分结果。
 *
 * <p>同时承载来源信息（ai/rule/manual）、提示词版本、模型、耗时、多归属率，
 * 用于写入 {@code DictAiFeeSplitItem} 并支撑后续缓存判断。</p>
 */
@Data
public class FeeSplitResult {

    /** 拆分出的原子项，按顺序排列 */
    private List<FeeSplitAtom> atoms = new ArrayList<>();

    /** 组合身份 = MD5(排序去重后的明细规范化名) */
    private String detailKey;

    /** 明细条数 */
    private int detailCount;

    /** 来源：ai / rule / manual */
    private String source = "rule";

    /** 提示词版本 */
    private String promptVersion;

    /** 模型名 */
    private String model;

    /** 模型耗时（毫秒） */
    private int latencyMs;

    /** 多归属率 = (总出现次数 - 明细数) / 明细数 */
    private BigDecimal multiAssignRate = BigDecimal.ZERO;

    /** 模型返回的未归类明细（业务上不允许，非空即判校验失败） */
    private List<String> unassigned = new ArrayList<>();

    /** 是否通过校验 */
    private boolean valid = true;

    /** 校验/降级说明 */
    private String remark;

    /**
     * 主归属判定：该明细在拆分结果中第一次出现的原子项即主归属。
     * <p>图片/签名只挂主归属那条业务检查项，避免合管项目重复出图。</p>
     */
    public boolean isPrimary(String detailRawName) {
        String normalized = DonghuaDictKeyUtil.normalizeName(detailRawName);
        for (FeeSplitAtom atom : atoms) {
            for (String item : atom.getItems()) {
                if (StrUtil.equals(DonghuaDictKeyUtil.normalizeName(item), normalized)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** 主归属原子项名；找不到返回 null */
    public String primaryAtomName(String detailRawName) {
        String normalized = DonghuaDictKeyUtil.normalizeName(detailRawName);
        for (FeeSplitAtom atom : atoms) {
            for (String item : atom.getItems()) {
                if (StrUtil.equals(DonghuaDictKeyUtil.normalizeName(item), normalized)) {
                    return atom.getName();
                }
            }
        }
        return null;
    }

    /** 是否存在未归类明细 */
    public boolean hasUnassigned() {
        return unassigned != null && !unassigned.isEmpty();
    }

    /** 全部明细（去重后），用于校验覆盖情况 */
    public Set<String> allDetailNames() {
        Set<String> set = new LinkedHashSet<>();
        for (FeeSplitAtom atom : atoms) {
            for (String item : atom.getItems()) {
                set.add(item);
            }
        }
        return set;
    }

    /** 总归属次数（含多归属） */
    public int totalAssignCount() {
        int c = 0;
        for (FeeSplitAtom atom : atoms) {
            c += atom.getItems() == null ? 0 : atom.getItems().size();
        }
        return c;
    }
}
