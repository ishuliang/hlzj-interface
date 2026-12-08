package com.hjk.init.hems.hemsinterface.domain.bo.donghua;

import com.alibaba.fastjson.annotation.JSONField;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * RP001 detailList 元素：收费项下的检查项
 */
@Data
public class Rp001Detail implements Serializable {
    private static final long serialVersionUID = 1L;
    private String itemId;
    private String itemDesc;
    private String itemResult;
    private String itemUom;
    private String referenceRange;
    /** 异常标识：N=正常/H=偏高/L=偏低 */
    private String exceptionTip;
    /** 检查所见（影像描述，PACS） */
    @JSONField(name = "JCSJ")
    private String jCSJ;
    /** 诊断意见（PACS） */
    @JSONField(name = "ZDYJ")
    private String zDYJ;
    private List<Rp001Img> imgList;
}
