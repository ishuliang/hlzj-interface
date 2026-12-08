package com.hjk.init.hems.hemsinterface.service.weining;

import com.alibaba.fastjson.JSONObject;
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

    /**
     * 初审通过（仅转发至三方，接口文档19）
     * 请求体：patientCode/operateId/operateTime/operateName/memo
     * @param dto
     * @return
     */
    ApiResponse initialReviewPass(JSONObject dto);

}
