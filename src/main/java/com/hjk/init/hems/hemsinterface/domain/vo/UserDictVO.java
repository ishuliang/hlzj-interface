package com.hjk.init.hems.hemsinterface.domain.vo;

import lombok.Getter;
import lombok.Setter;

/** 主检系统使用的体软人员信息。 */
@Getter
@Setter
public class UserDictVO {
    private String hospitalCode;
    private String userCode;
    private String userName;
    private String state;
}
