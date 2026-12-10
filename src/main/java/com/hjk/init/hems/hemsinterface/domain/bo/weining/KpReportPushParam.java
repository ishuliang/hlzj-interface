package com.hjk.init.hems.hemsinterface.domain.bo.weining;



import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * @author zlp
 * @description
 * @since 2025/5/14
 */
@Data
public class KpReportPushParam implements Serializable {
     private List<KpConclusionAndSuggestParam> conclusionAndSuggest;
     private List<KpDiseaseInfoParam> diseaseInfo;
    // private List<KpConclusionAndSuggestParam> conclusionAndSuggest;
    private String firstInspectionTime;
    private String firstInspectionDoctorId;
    private String firstInspectionDoctorName;
    private String finalInspectionTime;
    private String finalInspectionDoctorId;
    private String finalInspectionDoctorName;
    private String patientCode;

    /**
     * 所有结论拼接，蝶美需要
     */
    private String healthSuggest;
    /**
     * 体检结果
     */
    private String healthResult;
    // 状态：1=待初检、2=待终检、3=终检完成
    private String status;

    private String state;

    // 综述-仁济
    private String summary;

}
