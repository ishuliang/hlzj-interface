package com.hjk.init.hems.hemsinterface.domain.tr.shijitan;



import lombok.Data;

import javax.persistence.Column;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Transient;

@Data
@Table(name = "VocaPatientExamItemSign")
public class KpVocaPatientExamItemSign {
    @Id
    @Column(name = "ID_PatientExamItemSign")
    private Integer idPatientExamItemSign;

    @Column(name = "ExamItemSignName")
    private String examItemSignName;

    @Column(name = "ID_Patient")
    private Integer idPatient;

    @Column(name = "ID_PatientExamItem")
    private Integer idPatientExamItem;

    @Column(name = "ID_SevereLevel")
    private Integer idSevereLevel;

    @Column(name = "SignContent")
    private String signContent;

    @Column(name = "SignValue")
    private String signValue;

    @Column(name = "DisplayOrder")
    private String displayOrder;

    @Column(name = "OperateTime")
    private String operateTime;

    @Column(name = "OperateName")
    private String operateName;

    @Column(name = "ID_Operate")
    private Integer idOperate;

    @Column(name = "Note")
    private String note;

    /**
     * 注意：Describe 是 MySQL/OceanBase 的保留字（DESCRIBE 语句关键字），
     * tk.mybatis 查询时会拼出 "...,Describe,... FROM ..."，在 OceanBase 上直接报 SQL 语法错误；
     * 且项目内无任何地方读写该字段，故标记 @Transient 让 ORM 忽略该列（库中数据保留）。
     */
    @Transient
    @Column(name = "Describe")
    private String describe;

    @Column(name = "ID_ExamItemSign")
    private Integer idExamItemSign;


}
