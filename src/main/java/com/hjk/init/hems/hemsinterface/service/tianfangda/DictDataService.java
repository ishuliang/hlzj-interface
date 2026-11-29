package com.hjk.init.hems.hemsinterface.service.tianfangda;

import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.ConclusionSyncResultDTO;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.ConclusionUpdateBatchResultDTO;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.ConclusionUpdateParam;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.ConclusionUpdateResultDTO;
import com.hjk.init.hems.hemsinterface.domain.tr.DictUser;

import java.util.List;

/**
 * @author zlp
 * @description
 * @since 2026/2/28
 */
public interface DictDataService {

    /**
     * 同步用户
     */
    void syncUserDict();

    /**
     * 同步结论（体软 HTTP 结论字典接口，保留供手动调用）
     */
    void syncConclusionDict();

    /**
     * 从视图 futian_user.V_HL_AI_ZDJY 同步结论
     * <p>
     * 按【更新时间】过滤：起止时间传空即全量同步。
     * 按结论名称匹配 DictConclusion：同名则更新结论建议/结论解释/第三方结论编码（字段为空不覆盖），无则新增。
     *
     * @param startTime 更新时间起（yyyy-MM-dd HH:mm:ss），为空不过滤
     * @param endTime   更新时间止（yyyy-MM-dd HH:mm:ss），为空不过滤
     * @return 同步结果统计
     */
    ConclusionSyncResultDTO syncConclusionDictFromView(String startTime, String endTime);

    /**
     * 从视图 futian_user.V_HL_AI_ZDJY 同步近N天变更的结论（按【更新时间】比较）
     *
     * @param days 近N天
     * @return 同步结果统计
     */
    ConclusionSyncResultDTO syncConclusionDictRecentDays(int days);

    /**
     * 体软推送结论词条变更：更新主检 DictConclusion 的结论名与建议
     * <p>
     * 匹配优先级（名称优先）：旧结论名 oldConclusionName → 新结论名 conclusionName → 三方结论编码 thirdIdConclusion（兜底）；
     * 均未命中时默认不新增（allowInsert=true 才新增）。名称/建议均无变化时跳过、不刷新 OperateTime。
     *
     * @param param 更新参数
     * @return 单条处理结果
     */
    ConclusionUpdateResultDTO updateConclusionDict(ConclusionUpdateParam param);

    /**
     * 批量更新结论词条：逐条调用 {@link #updateConclusionDict(ConclusionUpdateParam)}，单条失败不影响其他条
     *
     * @param params 更新参数集合
     * @return 批量处理结果
     */
    ConclusionUpdateBatchResultDTO updateConclusionDictBatch(List<ConclusionUpdateParam> params);

    /**
     * 同步科室
     */
    void syncDept();
    /**
     * 同步收费项
     */
    void syncFeeItem();
    /**
     * 同步检查项
     */
    void syncExamItem();

    List<DictUser> userListByCache();

    void deptDictSync();

}
