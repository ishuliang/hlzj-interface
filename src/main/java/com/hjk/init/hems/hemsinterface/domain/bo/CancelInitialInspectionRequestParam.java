package com.hjk.init.hems.hemsinterface.domain.bo;

import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlRootElement;
import javax.xml.bind.annotation.XmlType;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-08-20 10:43
 */
@XmlRootElement(name = "PARALIST")
@XmlType(propOrder = { "patientId" })
public class CancelInitialInspectionRequestParam {

    private String patientId;

    public String getPatientId() {
        return patientId;
    }

    @XmlElement(name = "patientId")
    public void setPatientId(String patientId) {
        this.patientId = patientId;
    }


}
