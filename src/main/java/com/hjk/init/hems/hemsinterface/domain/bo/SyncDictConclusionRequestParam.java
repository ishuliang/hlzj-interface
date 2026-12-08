package com.hjk.init.hems.hemsinterface.domain.bo;

import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlRootElement;
import javax.xml.bind.annotation.XmlType;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-08-19 10:51
 */
@XmlRootElement(name = "PARALIST")
@XmlType(propOrder = { "pageSize", "pageNum" })
public class SyncDictConclusionRequestParam {

    private Integer pageSize;

    private Integer pageNum;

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
}
