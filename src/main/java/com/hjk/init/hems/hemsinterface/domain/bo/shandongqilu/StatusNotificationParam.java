package com.hjk.init.hems.hemsinterface.domain.bo.shandongqilu;

import lombok.Data;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2025-01-03 16:18
 */
@Data
public class StatusNotificationParam {

    private Integer idPatient;

    private String patientCode;

    private Integer status;

    private String operateId;

    private String orderCode;

    private String rptItemCode;

    private String refuseReason;

}
