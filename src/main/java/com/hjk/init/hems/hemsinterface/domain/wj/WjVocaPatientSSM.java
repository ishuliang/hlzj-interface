package com.hjk.init.hems.hemsinterface.domain.wj;


import lombok.Data;

import javax.persistence.Column;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;

/**
 * 
 * @TableName VocapatientSSM
 */
@Data
@Table(name = "VocapatientSSM")
public class WjVocaPatientSSM implements Serializable {
    /**
     *
     */
    @Id
    @Column(name = "id_patientSSM")
    private Integer idPatientSSM;

    /**
     *
     */
    @Column(name = "identity_card")
    private String identityCard;

    /**
     *
     */
    @Column(name = "id_pro")
    private Integer idPro;

    /**
     *
     */
    @Column(name = "first_title")
    private String firstTitle;

    /**
     *
     */
    @Column(name = "create_time")
    private String createtime;

    /**
     *
     */
    @Column(name = "patientName")
    private String patientName;

    /**
     *
     */
    @Column(name = "sex")
    private String sex;

    /**
     *
     */
    @Column(name = "age")
    private Integer age;

    /**
     *
     */
    @Column(name = "marriage")
    private String marriage;

    /**
     *
     */
    @Column(name = "phone")
    private String phone;

    /**
     *
     */
    @Column(name = "birthday")
    private String birthday;

    /**
     *
     */
    @Column(name = "id_patient")
    private Integer idPatient;

    /**
     *
     */
    @Column(name = "patientCode")
    private String patientCode;

    @Column(name = "IS_Finished")
    private Integer isFinished;

    private static final long serialVersionUID = 1L;
}