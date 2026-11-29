package com.hjk.init.hems.hemsinterface.domain.bo;


import lombok.Data;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;

/**
 * @Description:
 * @Project sync-questionnaire
 * @Copyright 2024 浙江禾连网络科技有限公司 All rights reserved.
 * @Author helian
 * @Date 2024/5/29 15:32
 * @Version V1.0
 */
@Data
public class DangerValueRequest {
    @NotNull
    private Integer idPatient;
    @NotEmpty
    private String patientThirdCode;
}
