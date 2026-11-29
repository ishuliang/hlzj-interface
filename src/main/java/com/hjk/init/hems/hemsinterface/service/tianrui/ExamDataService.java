package com.hjk.init.hems.hemsinterface.service.tianrui;

import com.hjk.init.hems.hemsinterface.domain.dto.DemonstrationReportObject;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * 体检数据
 */
public interface ExamDataService {

    /**
     * 同步历年数据
     */
    Boolean syncCalendarExamData() throws InterruptedException;


    /**
     * 同步历年数据至redis缓存
     */
    void syncCalendarExamDataToRedis();

    /**
     * 同步科室数据
     */
    void syncDepartData();

    /**
     * 同步字典结论数据
     */
    void syncDictConclusionData();

    /**
     * 同步体检数据
     *
     * @param patientCodes
     * @param realDemonstrationReportObjects
     */
    void syncExamData(List<String> patientCodes, List<DemonstrationReportObject> realDemonstrationReportObjects);

    /**
     * 查询近几天的没有录入的报告
     * @param days 近几天
     * @param limit 限制数量
     */
    void syncNotImportPatients(Integer days,Integer limit);

    /**
     * ftp文件同步
     */
    void ftpFilesSync(String idPatient);

    /**
     * 同步影像
     */
    void syncImage();

    /**
     * 同步分配信息
     */
    void syncAssignDoctorInfoTask();

    /**
     * 同步问卷字典数据
     */
    void syncDictQuestionnaire();
    /**
     * 补充遗漏字典问卷
     */
    void fillChoiceMissSub();



    void syncGeneralReport(String patientCodes);

    /**
     * 校验报告数据
     */
    void checkExamDataTask(Boolean sync,Integer limit);


    /**
     * 未初检的报告同步报告状态信息
     */
    void syncReportStatusTask(int day);

    void exportReportData(HttpServletResponse response, List<String> patientCodes);

    void importReportData(MultipartFile file);

    /**
     * 同步天瑞登记号
     */
    void syncVisitRegistrationNumber();

    /**
     * 同步天瑞延弃标识
     */
    void syncRejectFlag();

    /**
     * 同步院区标识
     */
    void syncHospitalCode();

    void syncCalendarData();

    void syncPhysicalTypeName();

    void syncRejectStatus(int day);

    void syncCalendarDataPatientCode(String patientCode, String date);

    void insertCalendarDataSyncRecord(String start, String end);

    void exportTrReportDataExcel(HttpServletResponse response, List<String> patientCodes, String isCalendar);

    void syncPhone();

    void ftpFileSync(String path);
}
