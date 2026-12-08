package com.hjk.init.hems.hemsinterface.domain.wj;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.persistence.*;
import java.io.Serializable;

@Data
@Table(name = "VocaPatient")
public class WjVocapatient implements Serializable {

    @Id
    @Column(name = "ID_Patient", insertable = false)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idPatient;

    @Column(name = "PatientCode")
    private String patientcode;

}
