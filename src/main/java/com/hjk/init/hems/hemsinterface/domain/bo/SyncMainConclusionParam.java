package com.hjk.init.hems.hemsinterface.domain.bo;

import com.alibaba.fastjson.annotation.JSONField;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import javax.xml.bind.annotation.XmlElement;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-08-28 09:42
 */
@Data
public class SyncMainConclusionParam {

    @JSONField(name = "rec_class")
    @JsonProperty("rec_class")
    private String recClass;

    @JSONField(name = "rec_content")
    @JsonProperty("rec_content")
    private String recContent;

    @JSONField(name = "guide_content")
    @JsonProperty("guide_content")
    private String guideContent;

    @JSONField(name = "sort_no")
    @JsonProperty("sort_no")
    private String sortNo;

    @JSONField(name = "pe_dept_code")
    @JsonProperty("pe_dept_code")
    private String deptCode;

    /**
     * 组合项代码
     */
    @JSONField(name = "item_assem_code")
    @JsonProperty("item_assem_code")
    private String itemAssemCode;

    /**
     * 检查项代码
     */
    @JSONField(name = "pe_item_code")
    @JsonProperty("pe_item_code")
    private String peItemCode;

}