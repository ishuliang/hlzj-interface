package com.hjk.init.hems.hemsinterface.domain.dto.ssm;

import lombok.Data;

@Data
public class AnswerRequest {
    //预约id
    private Integer reserveId;
    // 订单ID
    private String orderId;
    // 问卷token
    private String token;
    // 问卷时间
    private String finishTime;
    // 问卷问答详情
    private String questionResult;
}
