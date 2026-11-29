package com.hjk.init.hems.hemsinterface.domain.bo.shandongqilu;

import java.util.List;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-08-19 09:44
 */
public class PatientExamResultRequestParam {

    private Integer pageSize;

    private Integer pageNum;

    private String startDate;

    private String endDate;

    private Integer state;

    private List<String> patientCodes;

    public Integer getPageSize() {
        return pageSize;
    }

    public void setPageSize(Integer pageSize) {
        this.pageSize = pageSize;
    }

    public Integer getPageNum() {
        return pageNum;
    }

    public void setPageNum(Integer pageNum) {
        this.pageNum = pageNum;
    }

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

    public List<String> getPatientCodes() {
        return patientCodes;
    }

    public void setPatientCodes(List<String> patientCodes) {
        this.patientCodes = patientCodes;
    }
}
