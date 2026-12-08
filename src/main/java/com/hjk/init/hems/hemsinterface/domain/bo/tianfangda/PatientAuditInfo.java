package com.hjk.init.hems.hemsinterface.domain.bo.tianfangda;

import lombok.Data;

import java.io.Serializable;

@Data
public class PatientAuditInfo implements Serializable {
    
    private String patientCode;
    private String status;
    private AuditDetail auditInfo;
    

    

}