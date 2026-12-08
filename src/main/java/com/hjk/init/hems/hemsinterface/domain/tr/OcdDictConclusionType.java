package com.hjk.init.hems.hemsinterface.domain.tr;

import lombok.Data;

import javax.persistence.Column;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;

/**
 * 职业结论类型字典（ocd_dict_conclusion_type）。
 *
 * <p>源表主键列本身拼写为 concolusion_type_id，同步与映射必须保持该拼写，不得擅自纠正。</p>
 *
 * @author zlp
 * @since 2026-09-22
 */
@Data
@Table(name = "ocd_dict_conclusion_type")
public class OcdDictConclusionType implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 类型主键（源表列名拼写为 concolusion_type_id） */
    @Id
    @Column(name = "concolusion_type_id")
    private Integer concolusionTypeId;

    /** 结论类型名称 */
    @Column(name = "conclusion_type_name")
    private String conclusionTypeName;

    /** 稳定类型编码，被 ocd_dict_conclusion.conclusion_type_code 逻辑引用 */
    @Column(name = "conclusion_type_code")
    private String conclusionTypeCode;

    /** 录入提示 */
    @Column(name = "conclusion_type_hint")
    private String conclusionTypeHint;

    /** 检索简码 */
    @Column(name = "briefcode")
    private String briefcode;

    /** 章节编码 */
    @Column(name = "chapter_code")
    private String chapterCode;

    /** 显示顺序 */
    @Column(name = "display_order")
    private String displayOrder;

    /** 备注 */
    @Column(name = "note")
    private String note;

    /** 最后操作人 ID */
    @Column(name = "id_operate")
    private Integer idOperate;

    /** 最后操作人姓名 */
    @Column(name = "operate_name")
    private String operateName;

    /** 最后操作时间 */
    @Column(name = "operate_time")
    private String operateTime;

    /** 外部接口编码 */
    @Column(name = "interface_code")
    private String interfaceCode;
}
