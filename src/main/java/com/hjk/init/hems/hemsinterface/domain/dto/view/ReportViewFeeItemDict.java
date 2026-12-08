package com.hjk.init.hems.hemsinterface.domain.dto.view;

import lombok.Data;

import java.io.Serializable;

/**
 * 体软收费项字典视图（F08-I01 收费项映射用）。
 *
 * <p>来源：体软 DictFeeItem + DictDepart。用于把 {@code ocd_dict_factor_status_fee_item.id_fee_item}
 * 里保存的**体软收费项 id** 按名称映射成**主检收费项 id**。</p>
 *
 * @author zlp
 * @since 2026-09-22
 */
@Data
public class ReportViewFeeItemDict implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 体软收费项主键 ID_FeeItem */
    private Integer idFeeItem;

    /** 收费项名称 */
    private String feeItemName;

    /** 体软收费项院区编码（DictFeeItem.District）→ 写入主检 DictFeeItem.HospitalCode */
    private String district;

    /** 体软科室 ID_Depart */
    private Integer idDepart;

    /** 体软科室名称 */
    private String departName;
}
