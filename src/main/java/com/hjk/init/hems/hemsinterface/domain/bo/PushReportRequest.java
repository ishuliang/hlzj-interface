package com.hjk.init.hems.hemsinterface.domain.bo;

import lombok.Data;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName PushReportRequest.java
 * @Description 推送报告
 * @createTime 2024年06月26日 09:03:00
 */
@Data
public class PushReportRequest {

    /**
     * 体检人id
     */
    private Integer idPatient;
}
