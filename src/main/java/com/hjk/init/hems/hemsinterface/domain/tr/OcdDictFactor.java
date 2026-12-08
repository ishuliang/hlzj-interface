package com.hjk.init.hems.hemsinterface.domain.tr;

import lombok.Data;

import javax.persistence.Column;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;

/**
 * 危害因素字典（ocd_dict_factor）。
 *
 * <p>保留体软主键 factor_id，逻辑关联 ocd_dict_factor_type.factor_type_id。</p>
 *
 * @author zlp
 * @since 2026-09-22
 */
@Data
@Table(name = "ocd_dict_factor")
public class OcdDictFactor implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 危害因素主键 */
    @Id
    @Column(name = "factor_id")
    private Integer factorId;

    /** 危害因素类型 ID */
    @Column(name = "factor_type_id")
    private Integer factorTypeId;

    /** 危害因素名称 */
    @Column(name = "factor_name")
    private String factorName;

    /** CAS 编码 */
    @Column(name = "cas_code")
    private String casCode;

    /** 危害因素全称 */
    @Column(name = "factor_name_full")
    private String factorNameFull;

    /** 检索简码 */
    @Column(name = "briefcode")
    private String briefcode;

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

    /** 启用状态 */
    @Column(name = "is_state")
    private String isState;

    /** GBZ 编码 */
    @Column(name = "gbz")
    private String gbz;

    /** 疾控编码 */
    @Column(name = "cdc_code")
    private String cdcCode;
}
