package com.hjk.init.hems.hemsinterface.domain.vo;



import lombok.Data;

import java.util.List;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-08-07 19:03
 */
@Data
public class KpDangerValueRspVO {
    private String patientCode;

    private List<KpDangerValueVO> dangerValues;
}
