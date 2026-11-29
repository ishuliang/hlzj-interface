package com.hjk.init.hems.hemsinterface.domain.tr;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.persistence.*;

@Data
@Table(name = "VocaPatientExamItem")
public class VocaPatientExamItem {

    @Id
    @Column(name = "ID_PatientExamItem", insertable = false)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idPatientExamItem;

    @Column(name = "ID_Patient")
    private Integer idPatient;

    @Column(name = "ID_Depart")
    private Integer idDepart;

    @Column(name = "ID_PatientFeeItem")
    private Integer idPatientFeeItem;

    @Column(name = "ID_ExamItem")
    private Integer idExamItem;

    @Column(name = "ExamItemName")
    private String examItemName;

    @Column(name = "InterfaceCode1")
    private String interfaceCode1;

    @Column(name = "ExamItemValue")
    private String examItemValue;

    @Column(name = "ID_SevereLevel")
    private Integer idSevereLevel;

    @Column(name = "RangeValue")
    private String rangeValue;

    @Column(name = "Unit")
    private String unit;

    @Column(name = "LISTag")
    private String lisTag;

    @Column(name = "ID_Operate")
    private Integer idOperate;

    @Column(name = "OperateName")
    private String operateName;

    @Column(name = "OperateTime")
    private String operateTime;

    @Column(name = "Note")
    private String note;

    @Column(name = "ReportWarning")
    private Integer reportWarning;

    @Column(name = "AbnormalType")
    private String abnormalType;

    @Column(name = "AbnormalTypeCreateTime")
    private String abnormalTypeCreateTime;

    @Column(name = "DiagnosticResult")
    private String diagnosticResult;

    @ApiModelProperty("检查项小结")
    @Column(name = "conclusion")
    private String conclusion;

    /**
     * 检查项目第三方编码
     */
    @Column(name = "thirdItemCode")
    private String thirdItemCode;

    @Column(name = "isAbnormal")
    private Integer isAbnormal;

    @Transient
    private String sampleName;

    @Transient
    private String feeItemName;

    @Transient
    private Integer isNecessary;

    @Transient
    private String displayOrder;

    @Transient
    private String conditionExpression;


    /**
     * 检查人名称
     */
    @Column(name = "CheckDoctorName")
    private String checkDoctorName;
    /**
     * 检查人签名图片
     */
    @Column(name = "CheckDoctorNamePic")
    private String checkDoctorNamePic;
    /**
     * 复核人
     */
    @Column(name = "ReviewDoctorName")
    private String reviewDoctorName;
    /**
     * 复核人签名
     */
    @Column(name = "ReviewDoctorNamePic")
    private String reviewDoctorNamePic;
    /**
     * 检查日期
     */
    @Column(name = "CheckDate")
    private String checkDate;
    /**
     * 影像号
     */
    @Column(name = "ImageNumber")
    private String imageNumber;
    /**
     * 检查号
     */
    @Column(name = "CheckNumber")
    private String checkNumber;
    /**
     * 检查小组
     */
    @Column(name = "CheckGroupName")
    private String checkGroupName;

    @Column(name = "thirdVocaItemCode")
    private Integer thirdVocaItemCode;

}
