package com.hjk.init.hems.hemsinterface.domain.dto;

import lombok.Data;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName ThirdUserType.java
 * @Description 人员类型字典
 * @createTime 2024年11月05日 14:23:00
 */
@Data
public class ThirdUserType {

    /**
     * 编号
     */
    private String code;

    /**
     * 名称
     */
    private String name;

    /**
     * 启用状态 0=未启用 1=启用
     */
    private String status;

    /**
     * 是否是vip 1=vip
     */
    private String type;
}
