package com.hjk.init.hems.hemsinterface.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-08-07 19:02
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class DangerValueResponseVO {

    private Integer code;

    private String message;

    private String patientId;

    private DangerValueRspVO rsp;
}
