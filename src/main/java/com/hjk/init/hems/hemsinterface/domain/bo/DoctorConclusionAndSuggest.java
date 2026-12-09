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
public class DoctorConclusionAndSuggest implements Serializable {

    private String conclusionName;

    private String suggest;

    private String type;

    private Integer conclusionOrder;

    private String guidance;
}
