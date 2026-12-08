package com.hjk.init.hems.hemsinterface.domain.bo.donghua;

import lombok.Data;

import java.io.Serializable;

/**
 * 东华 RP004(查询结论建议库) 响应 ResultList 元素实体
 * 出参：diagnosisCode(结论代码) / diagnosisDesc(结论描述) / sort(顺序号) / advice(建议内容)
 *
 * @author zlp
 */
@Data
public class Rp004Conclusion implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 结论代码（第三方id） */
    private String diagnosisCode;
    /** 结论描述 */
    private String diagnosisDesc;
    /** 顺序号 */
    private Integer sort;
    /** 建议内容 */
    private String advice;
}
