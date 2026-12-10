package com.hjk.init.hems.hemsinterface.domain.bo;

import lombok.Data;
import java.util.List;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName QueryPatientCodeRequest.java
 * @Description 查询体检人编号
 * @createTime 2024年08月14日 14:17:00
 */
@Data
public class QueryPatientCodeRequest {

    /**
     * 状态 体检状态 -1=已执行 0=分科审核完 1=初检完 2=终审完
     */
    private Integer state;
    /**
     * 体检人编号集合
     */
    private List<String> patientCodes;

    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    private String startDate;

    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    private String endDate;

    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    private Integer assignState;
}
