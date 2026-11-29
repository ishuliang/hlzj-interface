package com.hjk.init.hems.hemsinterface.domain.bo.shandongqilu;

import lombok.Data;

@Data
public class GeneralStatusNotificationRequest {

    private String patientCode;

    private String status;

    private String operateId;
}
