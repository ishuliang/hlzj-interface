package com.hjk.init.hems.hemsinterface.domain.wj;

import lombok.Data;

import javax.persistence.Column;
import javax.persistence.Table;

/**
 * @Description:
 * @Project sync-questionnaire
 * @Copyright 2024 浙江禾连网络科技有限公司 All rights reserved.
 * @Author helian
 * @Date 2024/5/29 10:09
 * @Version V1.0
 */
@Table(name = "V_ZNZJ_AbnormalResult")
@Data
public class WjViewDangerValueCommon {
    /**
     * 用户编码
     */
    @Column(name = "PatientCode")
    private String patientCode;

    /**
     * 科室名称
     */
    @Column(name = "DepartName")
    private String departName;

    /**
     * 科室名称
     */
    @Column(name = "ExamItemName")
    private String examItemName;

    /**
     * 上报内容
     */
    @Column(name = "value")
    private String dangerDescription;

    /**
     * 异常分类
     */
    @Column(name = "AbnormalType")
    private String abnormalType;
}
