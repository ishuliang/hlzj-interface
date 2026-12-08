package com.hjk.init.hems.hemsinterface.service.weining;

import com.hjk.init.hems.hemsinterface.domain.bo.*;
import com.hjk.init.hems.hemsinterface.domain.bo.weining.ReportDataDTO;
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
