package com.hjk.init.hems.hemsinterface.domain.dto;

import lombok.Data;

/**
 * 体软结论重症级别同步数据。
 */
@Data
public class ConclusionSevereLevelSyncDTO {

    /**
     * 结论名。
     */
    private String conclusionName;

    /**
     * 体软原始重症级别，数值越大越严重。
     */
    private Integer physicalSevereLevel;
}
