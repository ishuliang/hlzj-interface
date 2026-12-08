package com.hjk.init.hems.hemsinterface.domain.bo;

import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlRootElement;
import javax.xml.bind.annotation.XmlType;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-08-27 15:57
 */
@XmlRootElement(name = "PARALIST")
@XmlType(propOrder = { "startDate", "endDate", "state" })
public class QueryReportNoRequestParam {

    private String startDate;

    private String endDate;

    private Integer state;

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

    public Integer getState() {
        return state;
    }

    @XmlElement(name = "state")
    public void setState(Integer state) {
        this.state = state;
    }
}
