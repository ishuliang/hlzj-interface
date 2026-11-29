package com.hjk.init.hems.hemsinterface.domain.bo.shandongqilu;

import lombok.Data;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2025-03-16 12:56
 */
@Data
public class ConclusionVO {

    private String orderCode;

    private String abnormalCode;

    private String abnormalName;

    private Integer type;

    private String rptItemCode;

    private String rptSubItemCode;

    private String keyWord;

    private String createTime;

    private Integer isCrisis;

    private String orderItemCodes;

    private Integer orderNum;
}
