package com.hjk.init.hems.hemsinterface.domain.bo.donghua;

import lombok.Data;
import java.io.Serializable;
import java.util.List;

@Data
public class PatientAuditInfo implements Serializable {
    
    private String patientCode;
    private String status;
    private AuditDetail auditInfo;
    

    

}