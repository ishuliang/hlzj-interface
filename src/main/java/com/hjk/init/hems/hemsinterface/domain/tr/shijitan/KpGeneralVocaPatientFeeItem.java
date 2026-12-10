package com.hjk.init.hems.hemsinterface.domain.tr.shijitan;



import lombok.Data;

import javax.persistence.*;
import java.math.BigDecimal;

@Data
@Table(name = "VocaPatientFeeItem")
public class KpGeneralVocaPatientFeeItem {
    @Id
    @Column(name = "ID_PatientFeeItem", insertable = false)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idPatientFeeItem;

    @Column(name = "ID_Patient")
    private Integer idPatient;

    @Column(name = "ID_FeeItem")
    private Integer idFeeItem;

    @Column(name = "FeeItemName")
    private String feeItemName;

    @Column(name = "ID_Depart")
    private Integer idDepart;

    @Column(name = "DepartName")
    private String departName;

    @Column(name = "Price")
    private BigDecimal price;

    /**
     * 实际金额factprice = groupPrice+personPrice
     */
    @Column(name = "FactPrice")
    private BigDecimal factprice;

    /**
     * 单位付费金额， factprice = groupPrice+personPrice
     */
    @Column(name = "GroupPrice")
    private BigDecimal groupPrice;

    /**
     * 个人付费金额, factprice = groupPrice+personPrice
     */
    @Column(name = "PersonPrice")
    private BigDecimal personPrice;

    @Column(name = "ID_Suit")
    private Integer idSuit;

    @Column(name = "IS_SuitType")
    private String isSuitType;

    @Column(name = "IS_FeeType")
    private String isFeeType;

    @Column(name = "IS_DataFrom")
    private String isDataFrom;

    @Column(name = "IS_LisState")
    private String isLisState;

    @Column(name = "IS_Register")
    private String isRegister;

    @Column(name = "ID_Register")
    private Integer idRegister;

    @Column(name = "RegisterName")
    private String registerName;

    @Column(name = "RegisterTime")
    private String registerTime;

    /**
     * 收费状态 0/null未收 1已收 2拟退 3部分收(团体部分未收，个人部分已收)
     */
    @Column(name = "IS_FeeState")
    private String isFeeState;

    @Column(name = "PaidScene")
    private String paidScene;

    @Column(name = "ID_FeeCharger")
    private Integer idFeeCharger;

    @Column(name = "FeeChargerName")
    private String feeChargerName;

    @Column(name = "FeeChargerTime")
    private String feeChargerTime;

    @Column(name = "IS_Print")
    private String isPrint;

    @Column(name = "ID_Print")
    private Integer idPrint;

    @Column(name = "PrintName")
    private String printName;

    @Column(name = "PrintTime")
    private String printTime;

    /**
     * 0/null:未发生 1:已检(有一个检查项开检就为已检) 2:延期(针对收费项) 3:弃检
     */
    @Column(name = "IS_Examine")
    private String isExamine;

    @Column(name = "ID_Examine")
    private Integer idExamine;

    @Column(name = "ExamineName")
    private String examineName;

    @Column(name = "ExamineTime")
    private String examineTime;

    @Column(name = "DelayTime")
    private String delayTime;

    @Column(name = "ExamineReason")
    private String examineReason;

    @Column(name = "IS_Consum")
    private String isConsum;

    @Column(name = "IS_Replace")
    private Integer isReplace;

    @Column(name = "ID_Operate")
    private Integer idOperate;

    @Column(name = "OperateName")
    private String operateName;

    @Column(name = "OperateTime")
    private String operateTime;

    @Column(name = "ID_SampleType")
    private Integer idSampleType;

    @Column(name = "SampleName")
    private String sampleName;

    @Column(name = "Note")
    private String note;

    @Column(name = "Source")
    private Integer source;

    @Column(name = "id_PayType")
    private Integer idPayType;

    @Column(name = "PayTypeStr")
    private String payTypeStr;

    @Column(name = "IsReExam")
    private Integer isReExam;

    @Column(name = "ID_GroupDetail")
    private Integer idGroupDetail;

    @Column(name = "LimitDiscount")
    private String limitDiscount;

    /**
     *  0 未挂起，默认值 1挂起但当前已正常 2 挂起
     */
    @Column(name = "IS_Suspend")
    private Integer isSuspend;

    @Column(name = "ID_Suspend")
    private Integer idSuspend;

    @Column(name = "SuspendName")
    private String suspendName;

    @Column(name = "SuspendTime")
    private String suspendTime;

    @Column(name = "IS_ManualExamine")
    private Integer isManualExamine;

    @Column(name = "ID_ManualExamine")
    private Integer idManualExamine;

    @Column(name = "ManualExamineName")
    private String manualExamineName;

    @Column(name = "ManualExamineTime")
    private String manualExamineTime;


    @Column(name = "BarCodeAcceptSerialNum")
    private Integer barCodeAcceptSerialNum;

    /**
     * 第三方收费项code
     */
    @Column(name = "thirdFeeCode")
    private String thirdFeeCode;

    @Column(name = "Summary")
    private String summary;

    @Column(name = "FeeItemGroup")
    private String feeItemGroup;

    /**
     * 检查人签名
     */
    @Column(name = "CheckDoctorNamePic")
    private String checkDoctorNamePic;
    /**
     * 审核人签名
     */
    @Column(name = "ReviewDoctorNamePic")
    private String reviewDoctorNamePic;
    /**
     * 审核人名称
     */
    @Column(name = "ReviewDoctorName")
    private String reviewDoctorName;

}
