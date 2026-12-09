package com.hjk.init.hems.hemsinterface.domain.bo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName HealthGuidance.java
 * @Description 健康指导
 * @createTime 2024年03月26日 14:26:00
 */

@Data
@AllArgsConstructor
@NoArgsConstructor
public class HealthGuidance implements Serializable {

    private String diseaseName;

    private String guidance;

    private Integer diseaseOrder;
}
