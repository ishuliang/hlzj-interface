package com.hjk.init.hems.hemsinterface.domain.dto;

import lombok.Data;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName diseaseInfoSuggest.java
 * » diseaseInfoSuggestbody[object]是结论与建议»» rec_classbodystring否结论分类 1 阳性,2 疾病»» rec_contentbodyinteger否结论名称»» sort_nobodystring否顺序»» pe_dept_codebodystring否科室编码»» guide_contentbodyinteger否建议»» pe_visit_idbodyinteger否体检次数» statebodyinteger是体检人状态 0 未总检 1 已总检» patientIdbodystring是体检人id
 * @Description 301推送结论建议信息
 * @createTime 2024年08月08日 07:20:00
 */
@Data
public class DiseaseInfoSuggestDTO {

    /**
     * 结论名称
     */
    private String rec_content;

    /**
     * 结论顺序
     */
    private String sort_no;

    /**
     * 科室编码
     */
    private String pe_dept_code;

    /**
     * 建议
     */
    private String guide_content;

    /**
     * 体检次数
     */
    private Integer pe_visit_id;

    /**
     * 组合项代码
     */
    private String item_assem_code;

    /**
     * 检查项代码
     */
    private String pe_item_code;

    /**
     * 结论分类
     */
    private String rec_class;

}
