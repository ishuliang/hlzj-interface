package com.hjk.init.hems.hemsinterface.service.zhongke;

import com.hjk.init.hems.hemsinterface.domain.bo.*;
import com.hjk.init.hems.hemsinterface.domain.bo.zhongke.ReportDataDTO;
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

    /**
     * 更新历年分科数据：读取 CalendarDataSyncRecord 中未更新过的记录，对本地已存在的历年体检号按三方数据刷新分科数据（只更新，不新增）
     */
    void updateCalendarDepartData();

    void insertCalendarDataSyncRecord(String start, String end);

    void syncRejectStatus(int days);

    void updateVocaPatientStatus(int days);

    void syncReport(String patientCode);

    void syncReportList(List<String> patientCodeList);

    void exportData(ExaminationFormImportBO examinationFormImportBO) throws InterruptedException;


    void syncGeneralReport(String patientCode) throws Exception;

    ApiResponse patientConclusions(String patientCode);

    ApiResponse pullConclusionsParam(String patientCode);
}
