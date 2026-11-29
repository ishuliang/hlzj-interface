package com.hjk.init.hems.hemsinterface.domain.tr;

import lombok.Data;

import javax.persistence.Column;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;

/**
 * 职业结论目录（ocd_dict_conclusion）。
 *
 * <p>conclusion_type_code 逻辑关联 ocd_dict_conclusion_type.conclusion_type_code；
 * disease_type 逻辑关联 ocd_dict_disease_type.disease_type_code。</p>
 *
 * @author zlp
 * @since 2026-09-22
 */
@Data
@Table(name = "ocd_dict_conclusion")
public class OcdDictConclusion implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 职业结论主键 */
    @Id
    @Column(name = "conclusion_id")
    private Integer conclusionId;

    /** 结论名称 */
    @Column(name = "conclusion_name")
    private String conclusionName;

    /** 结论类型编码 */
    @Column(name = "conclusion_type_code")
    private String conclusionTypeCode;

    /** 诊断标准 */
    @Column(name = "diagnostic_criteria")
    private String diagnosticCriteria;

    /** 建议 */
    @Column(name = "suggestion")
    private String suggestion;

    /** 检索简码 */
    @Column(name = "briefcode")
    private String briefcode;

    /** 显示顺序 */
    @Column(name = "display_order")
    private String displayOrder;

    /** 备注 */
    @Column(name = "note")
    private String note;

    /** 启用状态 */
    @Column(name = "is_state")
    private String isState;

    /** 疾病类型编码 */
    @Column(name = "disease_type")
    private String diseaseType;

    /** 最后操作人 ID */
    @Column(name = "id_operate")
    private Integer idOperate;

    /** 最后操作人姓名 */
    @Column(name = "operate_name")
    private String operateName;

    /** 最后操作时间 */
    @Column(name = "operate_time")
    private String operateTime;

    /** 疾控编码 */
    @Column(name = "cdc_code")
    private String cdcCode;

    /** GBZ 编码 */
    @Column(name = "gbz")
    private String gbz;
}
