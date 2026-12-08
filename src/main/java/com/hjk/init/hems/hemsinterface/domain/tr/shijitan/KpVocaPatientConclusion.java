package com.hjk.init.hems.hemsinterface.domain.tr.shijitan;

import lombok.Data;

import javax.persistence.Column;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;

@Data
@Table(name = "VocaPatientConclusion")
public class KpVocaPatientConclusion {
    @Id
    @Column(name = "ID_PatientConclusion", insertable = false)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idPatientConclusion;

    @Column(name = "ID_Patient")
    private Integer idPatient;

    @Column(name = "Conclusion_Name")
    private String conclusionName;

    @Column(name = "Suggest")
    private String suggest;

    @Column(name = "DisplayOrder")
    private Integer displayOrder;

    @Column(name = "healthProblemType")
    private String healthProblemType;

    @Column(name = "analysis")
    private String analysis;
}
