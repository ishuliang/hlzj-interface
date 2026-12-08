package com.hjk.init.hems.hemsinterface.domain.bo.tianfangda;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

@Data
public class AuditDetail implements Serializable {

    private String firstCheckAssignId;
    private String firstCheckAssignTime;
    private String firstCheckOperateId;
    private String firstCheckOperateTime;
    private String finalCheckAssignId;
    private String finalCheckAssignTime;
    private String finalCheckOperateId;
    private String finalCheckOperateTime;
    private List<RejectInfo> rejectInfos;
}