package com.hjk.init.hems.hemsinterface.domain.bo;

import lombok.Data;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName Beijing301PatientCodeResponse.java
 * @Description 北京301体检人编号返回
 * @createTime 2024年08月14日 14:33:00
 */
@Data
public class PatientCodeResponse {

    /**
     * 体检人编号 确定到人
     */
    private String patientId;

    /**
     * 次数
     */
    private Integer visitId;

    /**
     * 报告编号 唯一
     */
    private String patientCode;

    private String departStartTime;

    private String departEndTime;
}
