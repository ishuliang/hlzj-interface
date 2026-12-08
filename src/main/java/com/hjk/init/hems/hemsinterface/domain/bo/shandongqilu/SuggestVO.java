package com.hjk.init.hems.hemsinterface.domain.bo.shandongqilu;

import lombok.Data;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2025-03-16 12:59
 */
@Data
public class SuggestVO {

    private String orderCode;

    private Integer advType;

    private String advCode;

    private String advName;

    private String content;

    private Integer isStar;

    private Integer priority;

    private Integer orderNum;
}
