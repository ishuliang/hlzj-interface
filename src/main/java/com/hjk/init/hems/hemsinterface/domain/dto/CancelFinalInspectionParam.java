package com.hjk.init.hems.hemsinterface.domain.dto;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-08-27 16:48
 */
@Data
public class CancelFinalInspectionParam {

    @NotNull(message = "体检编号不能为空")
    private String idPatient;

    private Integer visitId;

    private String patientCode;

    @ApiModelProperty("拒绝医生id")
    private String refuseDoctorId;
    @ApiModelProperty("拒绝原因")
    private String refuseReason;
}
