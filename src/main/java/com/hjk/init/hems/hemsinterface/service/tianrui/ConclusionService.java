package com.hjk.init.hems.hemsinterface.service.tianrui;

import com.hjk.init.hems.hemsinterface.domain.bo.CancelInitialInspectionRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.TianRuiApiResponse;
import com.hjk.init.hems.hemsinterface.domain.dto.TianRuiGeneralReport;
import com.hjk.init.hems.hemsinterface.domain.vo.ReportStatusInfoVO;

import java.util.List;

public interface ConclusionService {

    /**
     *
     * 主检结论同步给第三方
     */
    void generalConclusionSync(List<Integer> idPatients,Integer popFlag);

    void testTianruiNumber();

    /**
     * 取消总检
     * @param request
     * @return
     */
    TianRuiApiResponse cancelInitialInspection(CancelInitialInspectionRequest request,Integer popFlag);


    /**
     * 推送报告
     * @param tianRuiGeneralReportList
     * @return
     */
    TianRuiApiResponse pushOneReport(List<TianRuiGeneralReport> tianRuiGeneralReportList,Integer popFlag);

    /**
     * 获取报告状态
     * @param patientCode
     * @return
     */
    ReportStatusInfoVO getReportStatus(String patientCode);
}
