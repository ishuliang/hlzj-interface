package com.hjk.init.hems.hemsinterface.domain.dto.beijing;

import lombok.Data;

/**
 * 审核信息
 */
@Data
public class TrAuditInfo {

    /**
     * 初检操作医生id
     */
    private String firstCheckOperateId;

    /**
     * 初检完成时间
     */
    private String firstCheckOperateTime;

    /**
     * 终检操作医生id
     */
    private String finalCheckOperateId;

    /**
     * 终检完成时间
     */
    private String finalCheckOperateTime;

    /**
     * 拒审信息
     */
    private TrRejectInfo trRejectInfo;
}
