package com.hjk.init.hems.hemsinterface.domain.bo.tianfangda;

import lombok.Data;

/**
 * 结论同步结果统计
 *
 * @author zlp
 * @since 2026/10/10
 */
@Data
public class ConclusionSyncResultDTO {

    /**
     * 视图读取条数
     */
    private int viewCount;

    /**
     * 新增条数
     */
    private int insertCount;

    /**
     * 更新条数
     */
    private int updateCount;

    /**
     * 跳过条数（结论名为空 / 视图内同名重复 / 建议与解释均无变化）
     */
    private int skipCount;

    /**
     * 是否因「已有同步在执行」而本轮跳过
     */
    private boolean concurrentSkip;

    /**
     * 统计摘要，用于日志与接口返回
     */
    public String summary() {
        if (concurrentSkip) {
            return "结论同步已在执行中，本次跳过";
        }
        return String.format("视图读取%d条，新增%d条，更新%d条，跳过%d条", viewCount, insertCount, updateCount, skipCount);
    }
}
