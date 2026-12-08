package com.hjk.init.hems.hemsinterface.domain.bo;


import lombok.Data;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;

/**
 * @Description: 取消初检请求
 * @Project sync-questionnaire
 * @Copyright 2024 浙江禾连网络科技有限公司 All rights reserved.
 * @Author helian
 * @Date 2024/5/29 15:32
 * @Version V1.0
 */
@Data
public class CancelInitialInspectionRequest {

    /**
     * 患者第三方编码
     */
    @NotEmpty
    private String patientThirdCode;

    /**
     * 取消医生id
     */
    @NotNull
    private Integer cancelDoctorId;
}
