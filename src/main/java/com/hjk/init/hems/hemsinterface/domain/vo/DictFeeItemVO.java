package com.hjk.init.hems.hemsinterface.domain.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * @author zlp
 * @description
 * @since 2025/7/14
 */
@Data
public class DictFeeItemVO implements Serializable {
    private static final long serialVersionUID = -5825772800846795648L;

    private String deptCode;
    private String feeItemSn;
    private String feeItemCode;
    private String feeItemName;
    private String state;
}
