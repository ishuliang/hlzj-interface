package com.hjk.init.hems.hemsinterface.domain.tr.shijitan;

import lombok.Data;

import javax.persistence.Column;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;

@Data
@Table(name = "VocaPatient")
public class KpVocaPatient {
    @Id
    @Column(name = "ID_Patient", insertable = false)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idPatient;

    @Column(name = "PatientCode")
    private String patientCode;

    @Column(name = "patientThirdCode")
    private String patientThirdCode;

    @Column(name = "PatientName")
    private String patientName;

    @Column(name = "Sex")
    private String sex;

    @Column(name = "Age")
    private String age;

    @Column(name = "Marriage")
    private String marriage;

    @Column(name = "Phone")
    private String phone;

    @Column(name = "IdentityCard")
    private String identityCard;

    @Column(name = "GroupName")
    private String groupName;

    @Column(name = "RegisterName")
    private String registerName;

    @Column(name = "RegisterTime")
    private String registerTime;

    @Column(name = "OrgName")
    private String orgName;

    @Column(name = "TaskName")
    private String taskName;

    @Column(name = "StartExamTime")
    private String startExamTime;

    @Column(name = "FinalExamTime")
    private String finalExamTime;

    @Column(name = "DepartMent")
    private String department;

    @Column(name = "UnitDepartName")
    private String unitDepartName;

    @Column(name = "FirstExamCode")
    private String firstExamCode;

    @Column(name = "firstExamlTime")
    private String firstExamlTime;

    @Column(name = "FinalExamCode")
    private String finalExamCode;

    @Column(name = "fianlExamTime")
    private String fianlExamTime;

    @Column(name = "IS_State")
    private Integer isState;

    @Column(name = "canPushReport")
    private Integer canPushReport;

    @Column(name = "isRunning")
    private Integer isRunning;

    @Column(name = "ThirdReportMd5")
    private String thirdReportMd5;
}
