package com.hjk.init.hems.hemsinterface.domain.bo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName ConclusionAndSuggest.java
 * @Description 结论与建议数据
 * @createTime 2024年03月26日 14:23:00
 */

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ConclusionAndSuggest implements Serializable {

    private String conclusionName;

    private String suggest;

    private String type;

    private Integer conclusionOrder;

    /**
     * 结论id
     */
    private Integer patientConclusionId;
    /**
     * 父结论id
     */
    private Integer pPatientConclusionId;
    /**
     * 1=合并结论 2=被合并结论 0=未合并结论
     */
    private Integer isMerge;
    private String deptCode;
}
