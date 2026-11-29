package com.hjk.init.hems.hemsinterface.domain.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * @author zlp
 * @description
 * @since 2025/7/14
 */
@Data
public class DictDeptItemVO implements Serializable {
    private static final long serialVersionUID = -3229471666916687996L;

    private String hospitalCode;
    private String deptSn;
    private String deptCode;
    private String deptName;
    private String state;

    private String sortNo;
}
