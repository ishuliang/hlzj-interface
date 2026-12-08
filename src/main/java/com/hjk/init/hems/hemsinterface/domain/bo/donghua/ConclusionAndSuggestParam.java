package com.hjk.init.hems.hemsinterface.domain.bo.donghua;

import io.swagger.annotations.ApiModel;
import lombok.Data;

import java.io.Serializable;

/**
 * @author zlp
 * @description
 * @since 2025/5/15
 */
@Data
@ApiModel("结论建议")
public class ConclusionAndSuggestParam implements Serializable {
    /**
     * 结论名
     */
    private String conclusionName;

    /**
     * 结论建议
     */
    private String suggest;

    /**
     * 疾病名称
     */
    private String diseaseName;

    /**
     * 疾病解释
     */
    private String diseaseExplain;

    /**
     * 结论排序 按照报告上的顺序
     */
    private String conclusionOrder;

    /**
     * 结论id
     */
    private String patientConclusionId;

    /**
     * 字典结论ID（Vocapatientconclusion.ID_Conclusion）——RP005 diagnosisList.diagnosisCode 优先取它，为空则取 patientConclusionId
     */
    private String idConclusion;
    /**
     * 父结论id
     */
    private int pPatientConclusionId;
    /**
     * 1=合并结论 2=被合并结论 0=未合并结论
     */
    private int isMerge;

    private String deptCode;

    private String guidance;

    /**
     * 结论依据（Vocapatientconclusion.conclusionBasis）——RP005 diagnosisList.positiveResult（阳性结果值）
     */
    private String conclusionBasis;

    /**
     * 科室第三方编码（VocaPatientDepart.thirdIdDepart，由 vpc.idDepart 关联）——RP005 diagnosisList.stationCode
     */
    private String stationCode;

    /**
     * 东华结论库ID（ThirdDictConclusion.ThirdId，按结论名匹配）——RP005 diagnosisList.DHDictionaryId
     */
    private String dhdictionaryId;
}
