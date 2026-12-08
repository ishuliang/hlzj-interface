package com.hjk.init.hems.hemsinterface.domain.bo;

import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlRootElement;
import javax.xml.bind.annotation.XmlType;
import java.util.List;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-08-28 09:37
 */
@XmlRootElement(name = "PARALIST")
public class SyncMainConclusionRequestParam {

    private String jsonStr;

    public String getJsonStr() {
        return jsonStr;
    }

    @XmlElement(name = "REQ")
    public void setJsonStr(String jsonStr) {
        this.jsonStr = jsonStr;
    }
}
