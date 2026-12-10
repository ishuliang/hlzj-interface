package com.hjk.init.hems.hemsinterface.domain.bo.zhongke;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

@Data
public class KpAuditDetail implements Serializable {

    private String firstCheckAssignId;
    private String firstCheckAssignTime;
    private String firstCheckOperateId;
    private String firstCheckOperateTime;
    private String finalCheckAssignId;
    private String finalCheckAssignTime;
    private String finalCheckOperateId;
    private String finalCheckOperateTime;
    private List<KpRejectInfo> rejectInfos;
}