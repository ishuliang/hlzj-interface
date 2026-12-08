package com.hjk.init.hems.hemsinterface.domain.bo.tianfangda;

import lombok.Data;

import java.io.Serializable;

/**
 * @author zlp
 * @description
 * @since 2025/5/14
 */
@Data
public class QueryReportNoRequestParam implements Serializable {
    private String startDate;

    private String endDate;

    private Integer state;

}
