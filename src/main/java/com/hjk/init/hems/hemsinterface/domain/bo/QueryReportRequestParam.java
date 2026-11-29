package com.hjk.init.hems.hemsinterface.domain.bo;

import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlRootElement;
import javax.xml.bind.annotation.XmlType;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-08-19 13:15
 */
@XmlRootElement(name = "PARALIST")
@XmlType(propOrder = { "idPatient", "visitId" })
public class QueryReportRequestParam {

    private String idPatient;

    private String visitId;

    public String getVisitId() {
        return visitId;
    }

    @XmlElement(name = "visitId")
    public void setVisitId(String visitId) {
        this.visitId = visitId;
    }

    public String getPatientId() {
        return idPatient;
    }

    @XmlElement(name = "idPatient")
    public void setIdPatient(String idPatient) {
        this.idPatient = idPatient;
    }
}
