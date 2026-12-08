package com.hjk.init.hems.hemsinterface.domain.dto.beijing;

import lombok.Data;

/**
 * 体软拒审信息
 */
@Data
public class TrRejectInfo {

    /**
     * 拒审操作人id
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
}
