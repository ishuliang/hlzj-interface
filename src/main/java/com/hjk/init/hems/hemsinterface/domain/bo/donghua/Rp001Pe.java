package com.hjk.init.hems.hemsinterface.domain.bo.donghua;

import com.alibaba.fastjson.annotation.JSONField;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * RP001 peList 元素：检查项目明细（对应收费项），detailList 为细项
 */
@Data
public class Rp001Pe implements Serializable {
    private static final long serialVersionUID = 1L;
    @JSONField(name = "YGFlag")
    private String ygFlag;
    /** 细项/检查项列表 */
    private List<Rp001Detail> detailList;
    private String stationCode;
    private String stationName;
    private String itemId;
    private String itemDesc;
    private String doctorName;
    private String examDate;
    private String diagnosis;
    private String reportFormat;
    private String cADoctorName;
    private String auditDoctorName;
}
