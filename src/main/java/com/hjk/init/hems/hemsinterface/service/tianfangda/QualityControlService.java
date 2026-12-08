package com.hjk.init.hems.hemsinterface.service.tianfangda;

import com.hjk.init.hems.hemsinterface.domain.bo.ApiResponse;

/**
 * 质控数据服务：按体检号 + 科室查询质控数据并推送体软系统
 *
 * @author zlp
 * @since 2026/2/28
 */
public interface QualityControlService {

    /**
     * 按体检号 + 科室ID查询质控数据，推送给三方质控接收地址
     *
     * @param patientCode 体检号
     * @param idDepart    科室ID
     * @return 推送结果（成功/失败）
     */
    ApiResponse pushQualityControlData(String patientCode, Integer idDepart);
}
