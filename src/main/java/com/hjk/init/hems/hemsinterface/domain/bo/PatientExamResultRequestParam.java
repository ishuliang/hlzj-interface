package com.hjk.init.hems.hemsinterface.domain.bo;


import java.util.List;
import javax.xml.bind.annotation.XmlTransient;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlRootElement;
import javax.xml.bind.annotation.XmlType;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-08-19 09:44
 */
@XmlRootElement(name = "PARALIST")
@XmlType(propOrder = { "pageSize", "pageNum", "startDate", "endDate", "state", "patientId", "visitId", "idOrg", "orgVisitId" })
public class PatientExamResultRequestParam {

    private Integer pageSize;

    private Integer pageNum;

    private String startDate;

    private String endDate;

    private String state;

    private String patientId;

    private String visitId;

    private String idOrg;

    private String orgVisitId;

    private List<String> patientCodes;

    @XmlTransient
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public List<String> getPatientCodes() {
        return patientCodes;
    }

    public void setPatientCodes(List<String> patientCodes) {
        this.patientCodes = patientCodes;
    }

    public Integer getPageSize() {
        return pageSize;
    }

    @XmlElement(name = "pageSize")
    public void setPageSize(Integer pageSize) {
        this.pageSize = pageSize;
    }

    public Integer getPageNum() {
        return pageNum;
    }

    @XmlElement(name = "pageNum")
    public void setPageNum(Integer pageNum) {
        this.pageNum = pageNum;
    }

    public String getStartDate() {
        return startDate;
    }

    @XmlElement(name = "startDate")
    public void setStartDate(String startDate) {
        this.startDate = startDate;
    }

    public String getEndDate() {
        return endDate;
    }

    @XmlElement(name = "endDate")
    public void setEndDate(String endDate) {
        this.endDate = endDate;
    }

    public String getState() {
        return state;
    }

    @XmlElement(name = "state")
    public void setState(String state) {
        this.state = state;
    }

    public String getPatientId() {
        return patientId;
    }

    @XmlElement(name = "patientId")
    public void setPatientId(String patientId) {
        this.patientId = patientId;
    }

    public String getVisitId() {
        return visitId;
    }

    @XmlElement(name = "visitId")
    public void setVisitId(String visitId) {
        this.visitId = visitId;
    }

    public String getIdOrg() {
        return idOrg;
    }

    @XmlElement(name = "idOrg")
    public void setIdOrg(String idOrg) {
        this.idOrg = idOrg;
    }

    public String getOrgVisitId() {
        return orgVisitId;
    }

    @XmlElement(name = "orgVisitId")
    public void setOrgVisitId(String orgVisitId) {
        this.orgVisitId = orgVisitId;
    }
}
