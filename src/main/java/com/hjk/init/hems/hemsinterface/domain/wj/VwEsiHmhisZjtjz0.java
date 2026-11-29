package com.hjk.init.hems.hemsinterface.domain.wj;

import lombok.Data;

import javax.persistence.Table;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName VwEsiHmhisZjtjz0.java
 * @Description 体检数据
 * @createTime 2024年05月30日 15:24:00
 */
@Data
@Table(name = "vw_esi_hmhis_zjtjz0 ")
public class VwEsiHmhisZjtjz0 {

    /**
     * 客户姓名
     */
    private String patientName;

    /**
     * 客户编号
     */
    private String patientCode;

    /**
     * 客户身份证号
     */
    private String patientIdCard;

    /**
     * 客户性别
     */
    private String patientGender;

    /**
     * 客户手机号
     */
    private String patientPhone;

    /**
     * 年龄
     */
    private String age;

    /**
     * 婚姻
     */
    private String marriage;

    /**
     * 客户出生日期
     */
    private String patientBirthDate;

    /**
     * 病史
     */
    private String medicalHistory;

    /**
     * 登记时间
     */
    private String registerTime;
}
