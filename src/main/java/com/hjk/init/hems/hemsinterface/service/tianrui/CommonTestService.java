package com.hjk.init.hems.hemsinterface.service.tianrui;


import java.util.List;

/**
 * 测试专用
 */
public interface CommonTestService {

    void testSyncUserDict();

    void testSyncUserType();

    void testSyncConclusionDict1();

    void testSyncConclusionDict2();

    void testSyncConclusionDict();

    void testSyncConclusionDictPlus();

    void testSyncQuestionDict1();

    void testSyncQuestionDict2();

    void testSyncDangerValue();

    void testSyncDeptDict();

    void testSyncReportStatus(String patientCode);

    void testSyncPacsPicture(List<String> tianRuiPatientCodes);

    void testSyncCalendarPhysicalInfo(String latestFinalExamTime);

    void testSyncLatestPhysicalInfo(List<String> patientCodes);

    void testSyncDeptInfo(List<String> patientCodes);

    void testSyncFeeItemInfo(List<String> patientCodes);

    void testSyncExamItemInfo(List<String> patientCodes);

    void testSyncConclusionAndSuggest(List<String> patientCodes);

    void testSyncHealthGuide(List<String> patientCodes);

    void updateFeeItemOrder();

    /**
     * 同步报告列表（包含历史报告）
     * @param patientCodeList 体检编号列表
     */
    void syncReportList(List<String> patientCodeList);

    /**
     * 同步单个报告（包含历史报告）
     * @param patientCode 体检编号
     */
    void syncReportPlus(String patientCode);

    /**
     * 通过Excel文件导入报告
     * @param file Excel文件
     */
    void importReportByFile(org.springframework.web.multipart.MultipartFile file);
}
