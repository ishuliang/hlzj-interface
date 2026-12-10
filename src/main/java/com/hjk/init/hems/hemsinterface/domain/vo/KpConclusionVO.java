package com.hjk.init.hems.hemsinterface.domain.vo;



import lombok.Data;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-08-08 13:24
 */
@Data
public class KpConclusionVO {

    private String patientConclusionId;

    private String conclusionName;

    private String pPatientConclusionId;

    private String suggest;

    private String conclusionOrder;

    private String diseaseExplain;

    private Integer isMerge;
}
