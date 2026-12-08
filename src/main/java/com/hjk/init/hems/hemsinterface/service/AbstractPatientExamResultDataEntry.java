package com.hjk.init.hems.hemsinterface.service;

import cn.hutool.core.collection.CollUtil;
import com.hjk.init.hems.hemsinterface.domain.bo.*;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewConclusionData;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewExamData;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatient;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientExamItem;

import java.util.Date;
import java.util.List;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName AbstractPatientExamResultQuery.java
 * @Description 检查结果查询
 * @createTime 2024年08月08日 11:16:00
 */
public abstract class AbstractPatientExamResultDataEntry {

    /**
     * 执行检查结果查询
     */
    public abstract void execute(Integer state);

    /**
     * 执行检查结果查询 是否需要根据体检编号过滤
     * @param state 体检状态
     * @param isFilterByPatientCode 是否需要根据体检编号过滤
     * @param startDate 起始日期
     * @param offsetDays 查询天数
     */
    public abstract void execute(Integer state, Boolean isFilterByPatientCode, Date startDate,Integer offsetDays);


    /**
     * 导入报告数据
     * @param patientInfoRequest
     */
    public abstract void importPatientExamData(PatientInfoRequest patientInfoRequest);

    /**
     * 导入报告数据
     * @param patientInfoRequest
     */
    public abstract void importPatientExamData(PatientInfoRequest patientInfoRequest,Boolean syncConclusion,Boolean syncStatus);

    /**
     * 查询时间范围内的报告编号
     */
    public abstract List<PatientCodeResponse> queryReportNo(QueryPatientCodeRequest queryPatientCodeRequest);

    /**
     * 查询体检报告
     */
    public abstract PatientInfoDataResponse getPatientInfoRequestList(QueryPatientCodeRequest queryPatientCodeRequest);

    /**
     * 指定条件拉取报告
     */
    public abstract void pullReportByCondition(QueryPatientCodeRequest queryPatientCodeRequest);

    /**
     * 校验接收的检查结果与目前的检查结果的一致性
     * @param examinationFormImportBO 接收的检查信息
     * @param vocaPatientExamItemList 目前的检查结果
     */
    public abstract Boolean checkExamItemConsistency(ExaminationFormImportBO examinationFormImportBO, List<VocaPatientExamItem> vocaPatientExamItemList);

    public void importPatient(List<String> patientCodes, boolean forceRePullData) {

    }
}
