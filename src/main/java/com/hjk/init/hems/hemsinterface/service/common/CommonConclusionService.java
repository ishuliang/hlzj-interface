package com.hjk.init.hems.hemsinterface.service.common;

import com.hjk.init.hems.hemsinterface.domain.bo.ConclusionResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.ExportGeneralOperateParam;
import com.hjk.init.hems.hemsinterface.domain.bo.ReportStatusResponse;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

public interface CommonConclusionService {

    /**
     *
     * 主检结论同步给体软
     */
    List<ConclusionResponse> generalConclusionSync(String patientCode);

    /**
     * 获取报告状态
     * @param patientCode
     * @return
     */
    ReportStatusResponse getReportStatus(String patientCode);

    /**
     * 重跑报告
     * @param patientCode
     * @return
     */
    Boolean reRunReport(String patientCode);

    /**
     * 导出体软主检操作日志
     * @param param
     * @param response
     * @return
     */
    void exportGeneralOperateLog(ExportGeneralOperateParam param, HttpServletResponse response);

    /**
     * 同步体软主检报告
     * @param patientCode
     */
    void syncGeneralReport(String patientCode) throws InterruptedException;

    /**
     * 同步影像图片 单拎出来，避免同步数据过慢
     */
    void syncCheckViewImage(String patientCode);
}
