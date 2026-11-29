package com.hjk.init.hems.hemsinterface.domain.tr;

import lombok.Data;

import javax.persistence.Column;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;

/**
 * 危害因素类型字典（ocd_dict_factor_type）。
 *
 * <p>目标库表结构与体软源表完全一致，字段名保持体软源表拼写；同步时保留体软主键 factor_type_id。</p>
 *
 * @author zlp
 * @since 2026-09-22
 */
@Data
@Table(name = "ocd_dict_factor_type")
public class OcdDictFactorType implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 危害因素类型主键 */
    @Id
    @Column(name = "factor_type_id")
    private Integer factorTypeId;

    /** 类型名称 */
    @Column(name = "type_name")
    private String typeName;

    /** 检索简码 */
    @Column(name = "briefcode")
    private String briefcode;

    /** 显示顺序（源表为字符串） */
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
