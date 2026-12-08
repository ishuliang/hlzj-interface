package com.hjk.init.hems.hemsinterface.domain.bo.tianfangda;

import lombok.Data;

import java.io.Serializable;

@Data
public class RejectInfo implements Serializable {

    private String rejectOperateId;
    private String rejectTime;
    private String rejectReson;
}