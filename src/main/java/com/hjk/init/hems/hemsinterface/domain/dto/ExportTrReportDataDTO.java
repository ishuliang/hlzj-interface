package com.hjk.init.hems.hemsinterface.domain.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * @author zlp
 * @description
 * @since 2025/6/5
 */
@Data
public class ExportTrReportDataDTO implements Serializable {
    private List<String> patientCodes;
    private String isCalendar;
}
