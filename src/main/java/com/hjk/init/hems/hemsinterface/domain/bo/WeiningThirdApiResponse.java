package com.hjk.init.hems.hemsinterface.domain.bo;

import com.alibaba.fastjson.annotation.JSONField;
import lombok.Data;

import java.io.Serializable;

/**
 * 卫宁专用第三方API响应类
 * @deprecated 仅用于字典结论同步，已改用手动JSON解析方式
 */
@Deprecated
@Data
public class WeiningThirdApiResponse<T> implements Serializable {
    private Integer code;
    private String message;

    @JSONField(name = "data")
    private T rsp;
}
