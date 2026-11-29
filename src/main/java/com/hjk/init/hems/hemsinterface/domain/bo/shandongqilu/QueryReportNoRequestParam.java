package com.hjk.init.hems.hemsinterface.domain.bo.shandongqilu;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-08-27 15:57
 */
public class QueryReportNoRequestParam {

    private String startDate;

    private String endDate;

    private Integer state;

    private String initialInspectionCode;

    private String finalInspectionCode;

    public String getStartDate() {
        return startDate;
    }

    public void setStartDate(String startDate) {
        this.startDate = startDate;
    }

    public String getEndDate() {
        return endDate;
    }

    public void setEndDate(String endDate) {
        this.endDate = endDate;
    }

    public Integer getState() {
        return state;
    }

    public void setState(Integer state) {
        this.state = state;
    }

    public String getInitialInspectionCode() {
        return initialInspectionCode;
    }

    public void setInitialInspectionCode(String initialInspectionCode) {
        this.initialInspectionCode = initialInspectionCode;
    }

    public String getFinalInspectionCode() {
        return finalInspectionCode;
    }

    public void setFinalInspectionCode(String finalInspectionCode) {
        this.finalInspectionCode = finalInspectionCode;
    }
}
