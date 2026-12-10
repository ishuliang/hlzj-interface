package com.hjk.init.hems.hemsinterface.domain.bo.zhongke;

import lombok.Data;

import java.io.Serializable;

@Data
public class KpPatientAuditInfo implements Serializable {
    
    private String patientCode;
    private String status;
    private KpAuditDetail auditInfo;
}