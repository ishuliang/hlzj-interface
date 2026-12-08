package com.hjk.init.hems.hemsinterface.service.tianfangda;

import com.hjk.init.hems.hemsinterface.domain.bo.ApiResponse;
import com.hjk.init.hems.hemsinterface.domain.dto.common.CancelInspectionDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.common.RejectInitialInspectionDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.common.ReportPushDTO;
import com.hjk.init.hems.hemsinterface.domain.vo.RejectInspectionRequestVO;

/**
 * @author zlp
 * @description
 * @since 2026/2/28
 */
public interface ReportDataService {
    /**
     * 打回分科
     * @param requestVO
     * @return
     */
    ApiResponse rejectInitialInspection(RejectInitialInspectionDTO requestVO);

    /**
     * 取消初检
     * @param dto
     * @return
     */
    ApiResponse cancelFirstInspection(CancelInspectionDTO dto);

    /**
     * 取消终检
     * @param dto
     * @return
     */
    ApiResponse cancelFinalInspection(CancelInspectionDTO dto);

    /**
     * 初检推送报告
     * @param dto
     * @return
     */
    ApiResponse pushInitialReport(ReportPushDTO dto);

    /**
     * 终检推送报告
     * @param dto
     * @return
     */
    ApiResponse pushFinalReport(ReportPushDTO dto);

    /**
     * 体软终检打回
     * @param requestVO
     * @return
     */
    ApiResponse rejectInspection(RejectInspectionRequestVO requestVO);


}
