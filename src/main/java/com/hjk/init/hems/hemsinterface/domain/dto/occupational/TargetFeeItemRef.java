package com.hjk.init.hems.hemsinterface.domain.dto.occupational;

import lombok.Data;

import java.io.Serializable;

/**
 * 主检收费项引用（F08-I01 收费项映射用）。
 *
 * @author zlp
 * @since 2026-09-22
 */
@Data
public class TargetFeeItemRef implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主检收费项主键 ID_FeeItem */
    private Integer idFeeItem;

    /** 收费项名称 */
    private String feeItemName;

    /** 主检科室 ID_Depart */
    private Integer idDepart;

    /**
     * 主检收费项的 InterfaceCode1。
     *
     * <p>本功能用它保存**体软收费项 ID_FeeItem**，作为跨系统的稳定关联键：
     * 一旦建立，后续同步即使体软改了收费项名称也能命中同一条，避免重复新建收费项。</p>
     */
    private String interfaceCode1;
}
