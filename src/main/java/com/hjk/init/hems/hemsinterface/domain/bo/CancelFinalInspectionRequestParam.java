package com.hjk.init.hems.hemsinterface.domain.bo;

import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlRootElement;
import javax.xml.bind.annotation.XmlType;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-08-27 17:03
 */
@XmlRootElement(name = "PARALIST")
@XmlType(propOrder = { "idPatient", "visitId" })
public class CancelFinalInspectionRequestParam {

    private String idPatient;

    private Integer visitId;

    public String getIdPatient() {
        return idPatient;
    }

    @XmlElement(name = "idPatient")
    public void setIdPatient(String idPatient) {
        this.idPatient = idPatient;
    }

    public Integer getVisitId() {
        return visitId;
    }

    @XmlElement(name = "visitId")
    public void setVisitId(Integer visitId) {
        this.visitId = visitId;
    }
}
