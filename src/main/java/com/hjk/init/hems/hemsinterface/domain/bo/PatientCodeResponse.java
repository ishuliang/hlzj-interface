package com.hjk.init.hems.hemsinterface.domain.bo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class PatientCodeResponse {
    @Schema(description = "体检人编号")
    private String patientId;
    @Schema(description = "体检次数")
    private Integer visitId;
    @Schema(description = "报告编号，唯一")
    private String patientCode;
    private String departStartTime;
    private String departEndTime;
}
