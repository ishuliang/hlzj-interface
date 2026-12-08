package com.hjk.init.hems.hemsinterface.domain.bo.tianfangda;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 结论字典批量更新结果
 *
 * @author zlp
 * @since 2026/11/16
 */
@Data
public class ConclusionUpdateBatchResultDTO {

    /**
     * 入参条数
     */
    private int total;

    /**
     * 更新成功条数
     */
    private int updated;

    /**
     * 新增条数
     */
    private int inserted;

    /**
     * 无变化跳过条数
     */
    private int skipped;

    /**
     * 未匹配条数
     */
    private int notFound;

    /**
     * 失败条数
     */
    private int failed;

    /**
     * 逐条处理结果
     */
    private List<ConclusionUpdateResultDTO> details = new ArrayList<>();

    /**
     * 统计摘要，用于接口 message 与日志
     */
    public String summary() {
        return String.format("共%d条，更新%d条，新增%d条，跳过%d条，未匹配%d条，失败%d条",
                total, updated, inserted, skipped, notFound, failed);
    }
}
