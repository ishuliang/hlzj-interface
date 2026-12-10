package com.hjk.init.hems.hemsinterface.domain.dto;



import lombok.Data;
import lombok.experimental.Accessors;

/**
 * @version 1.0
 * @Description:
 * @author: jxh
 * @date: 2021-04-01 11:08
 **/
@Data
@Accessors(chain = true)
public class KpOperate {
    private String operateName;
    private Integer idOperate;

}
