package com.hjk.init.hems.hemsinterface.domain.bo.tianfangda;

import com.hjk.init.hems.hemsinterface.domain.bo.ConclusionAndSuggest;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * @author zlp
 * @description
 * @since 2025/5/22
 */
@Data
public class ReportDataDTO implements Serializable {
    private String state;
    private String firstInspectionTime;
    private String firstInspectionDoctorId;
    private String firstInspectionDoctorName;
    private String finalInspectionTime;
    private String finalInspectionDoctorId;
    private String finalInspectionDoctorName;
    private List<ConclusionAndSuggest> conclusions;
}
