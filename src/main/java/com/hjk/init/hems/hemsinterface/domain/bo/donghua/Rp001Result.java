package com.hjk.init.hems.hemsinterface.domain.bo.donghua;

import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.annotation.JSONField;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 东华 RP001(查询分科结果) 响应 ResultList 实体
 * @author zlp
 */
@Data
public class Rp001Result implements Serializable {

    private static final long serialVersionUID = 1L;

    @JSONField(name = "HPNo")
    private String hpNo;
    @JSONField(name = "OrderSetsDesc")
    private String orderSetsDesc;
    @JSONField(name = "YGFlag")
    private String ygFlag;
    private String admId;
    private String age;
    private String auditDate;
    private String auditDoctor;
    private String checkDate;
    private String company;
    private JSONObject config;
    private String editDoc;
    private String hadImg;
    private String idCard;
    private String name;
    private String regNo;
    private Integer remoteFileFlag;
    private String sex;
    private String summaryDate;
    private String summaryDoctor;
    private String telephone;

    /** 各科室检查汇总列表 */
    private List<Rp001Negative> negativeList;
    /** 总检结论及健康建议列表 */
    private List<Rp001Summary> summaryList;
    /** 检查项目明细列表 */
    private List<Rp001Pe> peList;
}
