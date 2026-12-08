package com.hjk.init.hems.hemsinterface.domain.bo;

import lombok.Data;

/**
 * @Description:
 * @Project sync-questionnaire
 * @Copyright 2024 浙江禾连网络科技有限公司 All rights reserved.
 * @Author helian
 * @Date 2024/5/30 14:50
 * @Version V1.0
 */
@Data
public class InitialInspectionRejectionResponse {
    private Integer idPatient;
    private Integer status;
    private String message;
}
