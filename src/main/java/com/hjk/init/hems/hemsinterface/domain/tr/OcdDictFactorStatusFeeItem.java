package com.hjk.init.hems.hemsinterface.domain.tr;

import lombok.Data;

import javax.persistence.Column;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;

/**
 * 危害因素-岗位状态规则与收费项关系（ocd_dict_factor_status_fee_item）。
 *
 * <p>体软源码中没有 replace_fee_item_ids 字段；id_fee_item 逻辑关联目标库 DictFeeItem.ID_FeeItem，
 * 引用不存在的收费项时本批同步应失败并留下可定位日志，不得静默丢弃。</p>
 *
 * @author zlp
 * @since 2026-09-22
 */
@Data
@Table(name = "ocd_dict_factor_status_fee_item")
public class OcdDictFactorStatusFeeItem implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 关系主键 */
    @Id
    @Column(name = "factor_status_fee_item_id")
    private Integer factorStatusFeeItemId;

    /** 危害因素岗位规则 ID */
    @Column(name = "factor_status_id")
    private Integer factorStatusId;

    /** 收费项 ID */
    @Column(name = "id_fee_item")
    private Integer idFeeItem;

    /** 最后操作人 ID */
    @Column(name = "id_operate")
    private Integer idOperate;

    /** 最后操作人姓名 */
    @Column(name = "operate_name")
    private String operateName;

    /** 最后操作时间 */
    @Column(name = "operate_time")
    private String operateTime;

    /** 是否必检 */
    @Column(name = "is_necessary")
    private Integer isNecessary;
}
