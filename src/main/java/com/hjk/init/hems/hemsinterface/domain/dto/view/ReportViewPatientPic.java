package com.hjk.init.hems.hemsinterface.domain.dto.view;

import lombok.Data;

@Data
public class ReportViewPatientPic {

    private String patientCode;

    private byte[] pic;
}
