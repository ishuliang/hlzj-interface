package com.hjk.init.hems.hemsinterface.domain.tr;

import lombok.Data;

import javax.persistence.Column;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 收费项 AI 拆分映射：一行 = 一个明细归属某个原子收费项。
 *
 * <p>组合级字段（DetailKey / RawFeeName / Source / PromptVersion / Model 等）冗余存储，
 * 这样一张表即可同时充当「拆分规则」与「持久缓存」，不再需要单独的规则表。</p>
 */
@Data
@Table(name = "DictAiFeeSplitItem")
public class DictAiFeeSplitItem {

    @Id
    @Column(name = "ID", insertable = false)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 科室ID */
    @Column(name = "ID_Depart")
    private Integer idDepart;

    /** 组合身份 = MD5(排序去重后的明细规范化名) */
    @Column(name = "DetailKey")
    private String detailKey;

    /** 报文原始组合收费项名 */
    @Column(name = "RawFeeName")
    private String rawFeeName;

    /** 该组合明细数 */
    @Column(name = "DetailCount")
    private Integer detailCount;

    /** 原子收费项名（拆分结果） */
    @Column(name = "AtomName")
    private String atomName;

    /** 明细规范化名（去 ★/*） */
    @Column(name = "DetailName")
    private String detailName;

    /** 报文原始明细名（含 ★/*） */
    @Column(name = "DetailRawName")
    private String detailRawName;

    /** 原子项顺序 */
    @Column(name = "SortNo")
    private Integer sortNo;

    /** 1=主归属（图片/签名挂这条） 0=合管共享 */
    @Column(name = "IsPrimary")
    private Integer isPrimary;

    /** ai / rule / manual */
    @Column(name = "Source")
    private String source;

    /** 使用的提示词版本 */
    @Column(name = "PromptVersion")
    private String promptVersion;

    /** 模型名 */
    @Column(name = "Model")
    private String model;

    /** 多归属率 = (总出现次数 - 明细数) / 明细数 */
    @Column(name = "MultiAssignRate")
    private BigDecimal multiAssignRate;

    /** 1有效 0待复核 */
    @Column(name = "IsValid")
    private Integer isValid;

    /** 首次解析耗时 */
    @Column(name = "LatencyMs")
    private Integer latencyMs;

    /** 命中次数 */
    @Column(name = "HitCount")
    private Integer hitCount;

    @Column(name = "CreateTime")
    private Date createTime;

    @Column(name = "UpdateTime")
    private Date updateTime;
}
