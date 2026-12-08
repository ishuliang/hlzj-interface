package com.hjk.init.hems.hemsinterface.domain.tr;

import lombok.Builder;
import lombok.Data;

import javax.persistence.Column;
import javax.persistence.Table;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName PushReportCheckResult.java
 * @Description 推送报告结果校验
 * 报告编号  主检系统报告数据 体检软件报告数据 类型（结论名、建议、顺序）校验结果 校验状态 推送报告入参
 * @createTime 2024年09月03日 15:47:00
 */
@Data
@Table(name = "PushReportCheckResult")
@Builder
public class PushReportCheckResult {

    /**
     * 报告编号
     */
    @Column(name = "patientCode")
    private String patientCode;

    /**
     * 主检系统报告数据
     */
    @Column(name = "mainCheckReportData")
    private String mainCheckReportData;

    /**
     * 体检软件报告数据
     */
    @Column(name = "physicalExamReportData")
    private String physicalExamReportData;

    /**
     * 类型（结论名、建议、顺序）
     */
    @Column(name = "dataType")
    private String datatype;

    /**
     * 校验结果
     */
    @Column(name = "checkResult")
    private String checkResult;

    /**
     * 校验状态 未校验 校验通过 校验不通过
     */
    @Column(name = "checkStatus")
    private String checkStatus;



    /**
     * 推送报告入参
     */
    @Column(name = "pushReportParam")
    private String pushReportParam;

}
