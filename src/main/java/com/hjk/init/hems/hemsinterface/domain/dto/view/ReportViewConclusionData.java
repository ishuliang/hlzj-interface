package com.hjk.init.hems.hemsinterface.domain.dto.view;

import lombok.Data;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-09-04 14:48
 */
@Data
public class ReportViewConclusionData {

    //体检编号
    private String patientCode;

    //结论名
    private String conclusionName;

    //结论顺序
    private String conclusionOrder;

    //结论解释
    private String diseaseExplain;

    //结论建议
    private String conclusionSuggest;

    //问题类型
    private String conclusionType;

}
