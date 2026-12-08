package com.hjk.init.hems.hemsinterface.domain.tr;

import lombok.Data;

import javax.persistence.Column;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;

/**
 * 危害因素-岗位状态规则（ocd_dict_factor_status）。
 *
 * <p>业务逻辑键为 factor_id + status_code；职业病/职业禁忌证信息来自 occu_disease / occu_contrain
 * 两个描述文本，体软源码中不存在“规则-职业结论”关系表，同步不得引用 ocd_dict_factor_status_conclusion。</p>
 *
 * @author zlp
 * @since 2026-09-22
 */
@Data
@Table(name = "ocd_dict_factor_status")
public class OcdDictFactorStatus implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 规则主键 */
    @Id
    @Column(name = "factor_status_id")
    private Integer factorStatusId;

    /** 岗位状态编码，逻辑关联 sys_code_type.type_code（父级 position:status） */
    @Column(name = "status_code")
    private String statusCode;

    /** 危害因素 ID，逻辑关联 ocd_dict_factor.factor_id */
    @Column(name = "factor_id")
    private Integer factorId;

    /** 职业禁忌证描述文本 */
    @Column(name = "occu_contrain")
    private String occuContrain;

    /** 职业病描述文本 */
    @Column(name = "occu_disease")
    private String occuDisease;

    /** 问诊症状要求 */
    @Column(name = "inquiry_symptom")
    private String inquirySymptom;

    /** 体格检查要求 */
    @Column(name = "physical_exam")
    private String physicalExam;

    /** 必检实验室等项目说明 */
    @Column(name = "lab_etc_exam_req")
    private String labEtcExamReq;

    /** 选检实验室等项目说明 */
    @Column(name = "lab_etc_exam_opt")
    private String labEtcExamOpt;

    /** 检查周期（月） */
    @Column(name = "exam_months")
    private Integer examMonths;

    /** 检查周期文本 */
    @Column(name = "exam_months_text")
    private String examMonthsText;

    /** 备注 */
    @Column(name = "note")
    private String note;

    /** 最后操作人 ID */
    @Column(name = "id_operate")
    private Integer idOperate;

    /** 最后操作人姓名 */
    @Column(name = "operate_name")
    private String operateName;

    /** 最后操作时间 */
    @Column(name = "operate_time")
    private String operateTime;
}
