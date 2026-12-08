package com.hjk.init.hems.hemsinterface.service.tianfangda;

import com.hjk.init.hems.hemsinterface.domain.bo.*;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.ReportDataDTO;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.TianfangdaExamDetailDTO;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientExamItem;

import java.util.Date;
import java.util.List;

/**
 * @author zlp
 * @description
 * @since 2026/2/28
 */
public interface ExamDataService {
    void syncPatientByCodes(Integer state, List<String> patientCode);

    void syncPatientData(Integer state, Boolean isFilterByPatientCode, Date startTime, Integer offsetDays);

    void syncCalendarPatientData(Integer state, Boolean isFilterByPatientCode, Date startTime, Integer offsetDays);

    void importPatientExamData(PatientInfoRequest patientInfoRequest);

    void importPatientExamData(PatientInfoRequest patientInfoRequest, Boolean syncConclusion, Boolean syncStatus);

    List<PatientCodeResponse> queryReportNo(QueryPatientCodeRequest queryPatientCodeRequest);

    PatientInfoDataResponse getPatientInfoRequestList(QueryPatientCodeRequest queryPatientCodeRequest);

    void pullReportByCondition(QueryPatientCodeRequest queryPatientCodeRequest);

    Boolean checkExamItemConsistency(ExaminationFormImportBO examinationFormImportBO, List<VocaPatientExamItem> vocaPatientExamItemList);

    ApiResponse<ThirdApiResponse<ReportDataDTO>> queryReportConclusionsData(String patientCode);

    void syncAssignDoctorInfoTask(Integer days);

    void pullHistoryReport();

    void compensateFailedCalendarData();

    void insertCalendarDataSyncRecord(String start, String end);

    void syncRejectStatus(int days);

    void updateVocaPatientStatus(int days);

    void syncReport(String patientCode);

    void syncReportList(List<String> patientCodeList);

    void exportData(ExaminationFormImportBO examinationFormImportBO) throws InterruptedException;


    void syncGeneralReport(String patientCode) throws Exception;

    ApiResponse patientConclusions(String patientCode);

    ApiResponse pullConclusionsParam(String patientCode);

    /**
     * 将视图分科明细转换为 PatientInfoRequest（供质控待办同步复用同一套转换逻辑）
     *
     * @param patientCode 体检号
     * @param details     视图分科明细
     * @return 主检录入结构的体检人数据（含 deptInfos）
     */
    PatientInfoRequest convertToPatientInfoRequest(String patientCode, List<TianfangdaExamDetailDTO> details);

    /**
     * 将视图分科明细转换为单个科室的 DeptInfoRequest
     * （质控待办同步按「体检号+科室代码编号」分组后直接调用，确保与整单转换同一套口径）
     *
     * @param deptCode 科室代码编号（与推送报文 deptInfo.deptId 同值）
     * @param details  该科室下的视图分科明细
     * @return 分科数据
     */
    DeptInfoRequest convertToDeptInfoRequest(String deptCode, List<TianfangdaExamDetailDTO> details);
}
