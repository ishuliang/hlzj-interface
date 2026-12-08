package com.hjk.init.hems.hemsinterface.domain.bo;

import lombok.Builder;
import lombok.Data;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;

/**
 * @Description:
 * @Project sync-questionnaire
 * @Copyright 2024 浙江禾连网络科技有限公司 All rights reserved.
 * @Author helian
 * @Date 2024/5/30 13:49
 * @Version V1.0
 */
@Data
@Builder
public class InitialInspectionRejectionRequest {
    @Builder.Default
    private Integer popFlag = 1;

    @NotNull(message = "idPatient不能为空")
    private Integer idPatient;

    @NotEmpty(message = "departIds不能为空")
    private String departIds;

    private String refuseReason;

    @NotEmpty(message = "refuseDoctorId不能为空")
    private String refuseDoctorId;


    private Integer status;
    private String message;
}
