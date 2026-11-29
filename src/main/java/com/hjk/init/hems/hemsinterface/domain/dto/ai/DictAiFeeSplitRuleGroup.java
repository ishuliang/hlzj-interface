package com.hjk.init.hems.hemsinterface.domain.dto.ai;

import lombok.Data;

/**
 * 按「科室 + 组合指纹」聚合的拆分映射组（预热/升级用）。
 */
@Data
public class DictAiFeeSplitRuleGroup {

    /** 科室ID */
    private Integer idDepart;

    /** 组合指纹 = MD5(排序去重后的明细规范化名) */
    private String detailKey;

    /** 报文原始组合收费项名（同组取任一即可） */
    private String rawFeeName;

    /** 该组最小行ID，用作游标推进 */
    private Long minId;
}
