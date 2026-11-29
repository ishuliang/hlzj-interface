package com.hjk.init.hems.hemsinterface.domain.bo.donghua;

import lombok.Data;

import java.io.Serializable;

/** RP001 negativeList 元素：各科室检查汇总 */
@Data
public class Rp001Negative implements Serializable {
    private static final long serialVersionUID = 1L;
    private String item;
    private String itemDesc;
}
