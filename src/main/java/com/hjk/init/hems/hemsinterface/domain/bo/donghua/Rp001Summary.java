package com.hjk.init.hems.hemsinterface.domain.bo.donghua;

import lombok.Data;

import java.io.Serializable;

/** RP001 summaryList 元素：总检结论及健康建议 */
@Data
public class Rp001Summary implements Serializable {
    private static final long serialVersionUID = 1L;
    private String item;
    private String itemDesc;
}
