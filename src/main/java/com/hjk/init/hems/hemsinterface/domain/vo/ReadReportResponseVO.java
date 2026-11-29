package com.hjk.init.hems.hemsinterface.domain.vo;

import com.hjk.init.hems.hemsinterface.domain.dto.VerifyReportDTO;
import lombok.Data;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName ReadReportResponseVO.java
 * @Description 待校验报告响应
 * @createTime 2024年08月08日 08:07:00
 */
@Data
public class ReadReportResponseVO {

    private Integer code;

    private String message;

    private VerifyReportDTO rsp;
}
