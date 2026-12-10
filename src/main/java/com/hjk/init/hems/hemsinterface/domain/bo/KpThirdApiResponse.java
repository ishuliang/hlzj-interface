package com.hjk.init.hems.hemsinterface.domain.bo;



import lombok.Data;

import java.io.Serializable;

/**
 * @author zlp
 * @description
 * @since 2025/5/14
 */
@Data
@com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
public class KpThirdApiResponse<T> implements Serializable {
    /**
     * 返回状态 200=成功
     */
    private Integer code;

    /**
     * 返回信息
     */
    private String message;

    /**
     * data
     */
    private T rsp;
}
