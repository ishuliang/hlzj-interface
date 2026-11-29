package com.hjk.init.hems.hemsinterface.domain.dto.beijing;

import lombok.Data;

/**
 * 体检记录实体类
 */
@Data
public class ApplyRecord {
    /**
     * 体检编号
     */
    private String patientCode;

    /**
     * 姓名
     */
    private String patientName;

    /**
     * 病人医院内唯一ID，通过该ID可以关联病人在医院内所有记录
     */
    private String patientId;

    /**
     * 性别（1男 2女 3未知）
     */
    private String sex;

    /**
     * 年龄
     */
    private String age;

    /**
     * 婚姻状况（1未婚 2已婚 3未知）
     */
    private String marriage;

    /**
     * 体检类型
     */
    private String physicalTypeName;

    /**
     * 证件类型（不填默认为身份证）
     */
    private String cardType;

    /**
     * 证件号码
     */
    private String identityCard;

    /**
     * 单位名称
     */
    private String orgName;

    /**
     * 任务名称，对应的任务分组（批次分组）
     */
    private String taskName;

    /**
     * 手机号
     */
    private String phone;

    /**
     * 体检人状态（0登记；1已出结果；2已总检；3已终审）
     */
    private String state;

    /**
     * 单位联系人电话
     */
    private String contactsPhone;

    /**
     * 单位联系人姓名
     */
    private String contactsName;

    /**
     * 项目ID
     */
    private String itemCode;

    /**
     * 项目名
     */
    private String itemName;

    /**
     * 项目类型（1只有疾病评估项目 2包含营养评估项目）
     */
    private Integer itemType;

    /**
     * 营养系统问卷地址
     */
    private String questionnaireUrl;
}
