package com.hjk.init.hems.hemsinterface.domain.dto.occupational;

import lombok.Data;

import java.io.Serializable;

/**
 * 主检科室「名称 → ID_Depart」引用（F08-I01 新建收费项时挂科室用）。
 *
 * @author zlp
 * @since 2026-09-22
 */
@Data
public class DepartNameIdRef implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主检科室主键 ID_Depart */
    private Integer idDepart;

    /** 科室名称 */
    private String departName;
}
