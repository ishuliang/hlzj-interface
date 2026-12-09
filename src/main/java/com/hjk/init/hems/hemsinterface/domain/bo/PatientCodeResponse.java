package com.hjk.init.hems.hemsinterface.domain.bo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class PatientCodeResponse {
    private String patientCode;
}
