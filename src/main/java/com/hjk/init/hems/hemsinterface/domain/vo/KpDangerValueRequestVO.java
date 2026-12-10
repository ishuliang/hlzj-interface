package com.hjk.init.hems.hemsinterface.domain.vo;



import lombok.Data;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-08-07 19:06
 */
@Data
public class KpDangerValueRequestVO {

    private String patientId;

    private Integer pageNum;

    private Integer pageSize;

}
