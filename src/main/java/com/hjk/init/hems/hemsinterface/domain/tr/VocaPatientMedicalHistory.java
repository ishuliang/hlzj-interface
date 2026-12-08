package com.hjk.init.hems.hemsinterface.domain.tr;

import io.swagger.annotations.ApiModel;
import lombok.Data;

import javax.persistence.Column;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;

@ApiModel(description="VocaPatientMedicalHistory")
@Table(name="VocaPatientMedicalHistory")
@Data
public class VocaPatientMedicalHistory implements Serializable {

    @Id
    @Column(name = "ID_VocaMedicalHistory")
    private Integer idVocaMedicalHistory;

    @Column(name = "ID_Patient")
    private Integer idPatient;

    @Column(name = "ID_Depart")
    private Integer idDepart;

    @Column(name = "DepartName")
    private String departName;

    @Column(name = "TypeId")
    private Integer typeId;

    @Column(name = "TypeName")
    private String typeName;

    @Column(name = "ID_Operate")
    private Integer idOperate;

    @Column(name = "OperateName")
    private String operateName;

    @Column(name = "OperateTime")
    private String operateTime;

    @Column(name = "Content")
    private String content;

//    @Column(name = "Latest")
//    private Integer latest;

    private static final long serialVersionUID = 1L;
}