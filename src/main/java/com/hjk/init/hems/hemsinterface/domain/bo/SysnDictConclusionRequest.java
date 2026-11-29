package com.hjk.init.hems.hemsinterface.domain.bo;

import io.swagger.annotations.ApiModel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@ApiModel(description = "字典结论数据回传")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class SysnDictConclusionRequest {
    private String conclusionName;

    private String suggest;

    private Integer idSevereLevel;

    private String operatename;

    private String operatetime;

    private String analysis;
}