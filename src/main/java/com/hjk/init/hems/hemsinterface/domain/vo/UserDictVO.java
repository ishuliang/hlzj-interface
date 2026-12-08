package com.hjk.init.hems.hemsinterface.domain.vo;

import lombok.Data;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-08-07 13:48
 */
@Data
public class UserDictVO {
    // 院区
    private String hospitalCode;

    // 院区名称
    private String hospitalName;

    //人员唯一编码
    private String userCode;

    //人员姓名
    private String userName;

    //登录名 -工号
    private String loginName;

    //启用状态 1-启用 2-禁用
    private String state;
    // 工号
    private String number;
    // 签名
    private String userSign;

    // 职务
    private String positionType;
}
