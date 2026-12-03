package com.hjk.znzj.domain.bo.kangping;

import lombok.Data;

/** 体软报告编号查询报文。 */
@Data
public class QueryReportNoRequestParam {
    private String startDate;
    private String endDate;
    private Integer state;
}
