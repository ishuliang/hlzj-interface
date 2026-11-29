package com.hjk.init.hems.hemsinterface.domain.bo.shandongqilu;

import lombok.Data;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2025-04-08 22:22
 */
@Data
public class InitialReportRequestParam {

    private Integer idPatient;

    private String patientCode;

    private Integer operateId;

    private String orderCode;

    private String finalExamTime;

}
