package com.hjk.init.hems.hemsinterface.domain.bo.zhongke;

import lombok.Data;

import java.io.Serializable;

@Data
public class KpRejectInfo implements Serializable {

    private String rejectOperateId;
    private String rejectTime;
    private String rejectReson;
}