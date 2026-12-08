package com.hjk.init.hems.hemsinterface.domain.tr;

import lombok.Data;

import javax.persistence.Column;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;

@Data
@Table(name = "PatientDeptItemCheckUrl")
public class PatientDeptItemCheckUrl {
    @Id
    @Column(name = "ID_PatientDeptItemCheckUrl", insertable = false)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idPatientDeptItemCheckUrl;

    @Column(name = "ID_PatientDepart")
    private Integer idPatientDepart;

    @Column(name = "DeptCheckFileUrl")
    private String deptCheckFileUrl;

    @Column(name = "DeptCheckFileType")
    private String deptCheckFileType;

    @Column(name = "DeptCheckFileName")
    private String deptCheckFileName;
}
