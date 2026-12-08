package com.hjk.init.hems.hemsinterface.domain.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * @author zlp
 * @description
 * @since 2025/7/14
 */
@Data
public class DictExamItemVO implements Serializable {
    private static final long serialVersionUID = -1832703539119600162L;

    private String examItemSn;
    private String examItemCode;
    private String examItemName;
    private String state;
    private String deptSn;
    private String deptCode;
    private String deptName;
}
