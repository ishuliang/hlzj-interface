package com.hjk.init.hems.hemsinterface.domain.tr;

import lombok.Data;
import lombok.experimental.Accessors;

import javax.persistence.*;
import java.io.Serializable;

/**
 * (Vocapatientextend)实体类
 *
 * @author jxh
 * @since 2021-04-20 10:17:56
 */
@Table(name = "VocaPatientExtend")
@Data
@Accessors(chain = true)
public class VocaPatientExtend implements Serializable {    private static final long serialVersionUID = -37407049810647127L;
    @Column(name = "ID_PatientExtend", insertable = false)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idPatientExtend;

    @Column(name = "ID_Patient")
    private Integer idPatient;

    @Column(name = "OcdFactorId")
    private String ocdFactorId;

    @Column(name = "OcdFactorName")
    private String ocdFactorName;

    @Column(name = "OcdFactorType")
    private String ocdFactorType;

    @Column(name = "PositionStatus")
    private String positionStatus;

    @Column(name = "RegisteredType")
    private String registeredType;

    @Column(name = "MarriageType")
    private String marriageType;

    @Column(name = "RegisteredAddress")
    private String registeredAddress;

    @Column(name = "RegisteredAddressDetail")
    private String registeredAddressDetail;

    @Column(name = "Postcode")
    private String postcode;

    @Column(name = "MarriageCheckYear")
    private String marriageCheckYear;

    @Column(name = "MarriageCheckCode")
    private String marriageCheckCode;

    @Column(name = "PatientSign")
    private byte[] patientSign;

    @Column(name = "MarriageOpinion")
    private String marriageOpinion;

    @Column(name = "MarriageOpinionType")
    private String marriageOpinionType;

    @Column(name = "ID_Operate")
    private Integer idOperate;

    @Column(name = "OperateName")
    private String operateName;

    @Column(name = "OperateTime")
    private String operateTime;

    @Column(name = "PhysicalTypes")
    private String physicalTypes;

    @Column(name = "Nation")
    private String nation;

    @Column(name = "EducationLevel")
    private String educationLevel;
    @Column(name = "LifeHistory")
    private String lifeHistory;

    @Column(name = "PastMedicalHistory")
    private String pastMedicalHistory;

    @Column(name = "FamilyHistory")
    private String familyHistory;

    @Column(name = "PhysicalTypeName")
    private String physicalTypeName;

    @Column(name = "Opinion")
    private String opinion;

    @Column(name = "PrintTime")
    private String printTime;


    @Transient
    private String positionStatusName;

    @Column(name = "OccupationType")
    private String occupationType;
    @Column(name = "ScopeOfEngagement")
    private String scopeOfEngagement;
    @Column(name = "EnterpriseName")
    private String enterpriseName;

    @Column(name = "Profession")
    private String profession;
    @Column(name = "OtherProfession")
    private String otherProfession;
    @Column(name = "RadiateProfession")
    private String radiateProfession;
    @Column(name = "StartFactorDate")
    private String startFactorDate;
    @Column(name = "SeniorityYear")
    private Integer seniorityYear;
    @Column(name = "SeniorityMonth")
    private Integer seniorityMonth;
    @Column(name = "FactorYear")
    private Integer factorYear;
    @Column(name = "FactorMonth")
    private Integer factorMonth;
    @Column(name = "Company")
    private Integer company;

    @Column(name = "ReExamIdPatient")
    private Integer reExamIdPatient;
    @Column(name = "ReExamState")
    private Integer reExamState;

    @Column(name = "Relation")
    private String relation;

    @Column(name = "RelationPhone")
    private String relationPhone;


    //总检会诊医生
    @Column(name = "ConsultantFinalExamIds")
    private String consultantFinalExamIds;
    @Column(name = "ConsultantFinalExamNames")
    private String consultantFinalExamNames;

    //总检复审会诊医生
    @Column(name = "ConsultantExaminedIds")
    private String consultantExaminedIds;
    @Column(name = "ConsultantExaminedNames")
    private String consultantExaminedNames;

    //总检终审会诊医生
    @Column(name = "ConsultantFinalJudgmentIds")
    private String consultantFinalJudgmentIds;
    @Column(name = "ConsultantFinalJudgmentNames")
    private String consultantFinalJudgmentNames;

    // 登记号
    @Column(name = "VisitRegistrationNumber")
    private Integer visitRegistrationNumber;

    @Column(name = "PatientTypeName")
    private String patientTypeName;

    // 登记号
    @Column(name = "VisitRegistrationNumberStr")
    private String visitRegistrationNumberStr;

    @Column(name = "refuseReason")
    private String refuseReason;
    @Column(name = "ID_refuse")
    private String idRefuse;
    @Column(name = "Name_refuse")
    private String nameRefuse;
}
