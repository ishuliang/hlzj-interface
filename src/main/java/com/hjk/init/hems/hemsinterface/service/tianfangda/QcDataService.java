package com.hjk.init.hems.hemsinterface.service.tianfangda;

import com.hjk.init.hems.hemsinterface.domain.bo.ApiResponse;

/**
 * 天方达质控数据服务
 *
 * @author zlp
 * @since 2026/2/28
 */
public interface QcDataService {

    /**
     * 质控待办同步：读取近N天「质控未完成」的分科数据，按 体检号+科室 计算MD5，
     * MD5 变化时先删旧数据、再写入中间表并推送主检系统。
     *
     * @param days 统计近N天（按【分科开始时间】）
     * @return 同步结果描述
     */
    ApiResponse syncQcPendingDepartData(int days);

    /**
     * 按体检号重推质控分科数据（测试/补偿用）
     * <p>
     * 查中间表 tianfangdaQcData 中该体检号「未推送或推送失败」（PushState 非 1）的记录，重新推送主检服务。
     *
     * @param patientCode 体检号
     * @return 重推结果描述
     */
    ApiResponse retryPushByPatientCode(String patientCode);

    /**
     * 接收主检质控回传并转发三方（不查库，纯转发）
     *
     * @param requestBody 调用方传入的原始报文
     * @return 转发结果
     */
    ApiResponse forwardQcData(String requestBody);
}
