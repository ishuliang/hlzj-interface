package com.hjk.znzj.domain.bo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class ThirdApiResponse<T> {
    private Integer code;
    private String message;
    private T rsp;
}
