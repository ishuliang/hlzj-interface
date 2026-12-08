package com.hjk.init.hems.hemsinterface.domain.dto;

import lombok.Data;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName ReportRejectInfos.java
 * @Description  *     "rejectInfos": [
 *  *       {
 *  *         "rejectOperateId": "string",
 *  *         "rejectTIme": "string",
 *  *         "rejectReson": "string"
 *  *       }
 *  *     ]
 * @createTime 2025年05月22日 11:21:00
 */
@Data
public class ReportRejectInfoDTO {

    /**
     * 拒审人
     */
    private String rejectOperateId;

    /**
     * 拒审时间
     */
    private String rejectTime;

    /**
     * 拒审原因
     */
    private String rejectReason;

    /**
     * 拒审类型
     */
    private String rejectType;


}
