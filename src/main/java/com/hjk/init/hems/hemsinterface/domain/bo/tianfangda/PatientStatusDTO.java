package com.hjk.init.hems.hemsinterface.domain.bo.tianfangda;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * @author zlp
 * @description
 * @since 2025/7/14
 */
@Data
public class PatientStatusDTO implements Serializable {
    private static final long serialVersionUID = 6459597082017109974L;

    private String patientCode;
    // 分科状态 1=完成 0=未完成
    private String departmentStatus;
    // 初检状态 1=完成 0=未完成
    private String firstCheckStatus;
    // 终审状态 1=完成 0=未完成
    private String finalCheckStatus;

    @ApiModelProperty("初检医生签名")
    private String firstInspectionDoctorNamePic;
    @ApiModelProperty("终检医生签名")
    private String finalInspectionDoctorNamePic;
    @ApiModelProperty("初检时间")
    private String firstInspectionTime;
    @ApiModelProperty("终检时间")
    private String finalInspectionTime;
    @ApiModelProperty("初检医生id")
    private String firstInspectionDoctorId;
    @ApiModelProperty("终检医生id")
        private String finalInspectionDoctorId;
    @ApiModelProperty("初检医生名称")
    private String firstInspectionDoctorName;
    @ApiModelProperty("终检医生名称")
    private String finalInspectionDoctorName;
}
