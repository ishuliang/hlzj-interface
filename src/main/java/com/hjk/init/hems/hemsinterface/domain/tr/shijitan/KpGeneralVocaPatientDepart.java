package com.hjk.init.hems.hemsinterface.domain.tr.shijitan;




import lombok.Data;
import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;


@Table(name = "VocaPatientDepart")
@Data
public class KpGeneralVocaPatientDepart {

    @Id
    @Column(name = "ID_PatientDepart", insertable = false)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idPatientDepart;

    @Column(name = "ID_Patient")
    private Integer idPatient;

    @Column(name = "ID_Depart")
    private Integer idDepart;

    @Column(name = "DepartName")
    private String departName;

    @Column(name = "IS_State")
    private String isState;

    @Column(name = "Summary")
    private String summary;

    @Column(name = "ID_Summary")
    private Integer idSummary;

    @Column(name = "SummaryName")
    private String summaryName;

    @Column(name = "SummaryTime")
    private String summaryTime;

    @Column(name = "ID_Audit")
    private Integer idAudit;

    @Column(name = "AuditName")
    private String auditName;

    @Column(name = "AuditTime")
    private String auditTime;

    @Column(name = "ID_Operate")
    private Integer idOperate;

    @Column(name = "OperateName")
    private String operateName;

    @Column(name = "OperateTime")
    private String operateTime;

    @Column(name = "Note")
    private String note;

    @Column(name = "ID_Print")
    private Integer idPrint;

    @Column(name = "PrintName")
    private String printName;

    @Column(name = "PrintTime")
    private String printTime;

    @Getter
    @Setter
    /**
     * 是否被拒审 0否 1是
     */
    @Column(name = "Rejected")
    private String rejected;

    @Getter
    @Setter
    @Column(name = "RejectedMsg")
    private String rejectedMsg;

    /**
     * 标注时间
     */
    @Getter
    @Setter
    @Column(name = "AnnotationTime")
    private String annotationTime;

    /**
     * 标准化状态 1：未标准化 2：部分标准化 3：已标准化
     */
    @Getter
    @Setter
    @Column(name = "StandardizeStatus")
    private Integer standardizeStatus;

    /**
     * 标准化数据
     */
    @Getter
    @Setter
    @Column(name = "StandardData")
    private String standardData;

    /**
     * 标注人
     */
    @Getter
    @Setter
    @Column(name = "Annotator")
    private Integer annotator;
    @Getter
    @Setter
    @Column(name = "UnderlineSummary")
    private String underlineSummary;

    /**
     * 第三方科室id
     */
    @Getter
    @Setter
    @Column(name = "thirdIdDepart")
    private String thirdIdDepart;

    /**
     * 排序号
     */
    @Transient
    private String displayOrder;





}
