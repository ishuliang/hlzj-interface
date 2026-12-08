package com.hjk.init.hems.hemsinterface.domain.bo;

import lombok.Builder;
import lombok.Data;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName TianRuiResponse.java
 * @Description 天瑞返回结果
 * @createTime 2024年06月19日 14:06:00
 */
@Data
@Builder
public class TianRuiApiResponse {

    /**
     * 返回状态 1=成功 0=失败
     */
    private Integer status;

    /**
     * 返回信息
     */
    private String message;


    /**
     * 是否成功
     * @return
     */
    public Boolean isSuccess() {
        return status == 1 || status == 3;
    }
}
