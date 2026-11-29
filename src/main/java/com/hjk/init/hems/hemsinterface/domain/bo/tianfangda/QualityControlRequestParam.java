package com.hjk.init.hems.hemsinterface.domain.bo.tianfangda;

import lombok.Data;

import java.io.Serializable;

/**
 * 质控数据查询请求参数（外部调用方传入）
 *
 * @author zlp
 * @since 2026/2/28
 */
@Data
public class QualityControlRequestParam implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 体检号
     */
    private String patientCode;

    /**
     * 科室ID
     */
    private Integer idDepart;
}
