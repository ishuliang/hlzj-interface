package com.hjk.init.hems.hemsinterface.domain.dto;

import lombok.Data;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName CalendarDataRecordDto.java
 * @Description 日历同步数据记录
 * @createTime 2024年06月04日 22:27:00
 */
@Data
public class CalendarDataSyncRecordDTO {

    /**
     * 终审日期
     */
    private String finalExamDate;

    /**
     * 原报告数量
     */
    private Integer originalReportNum;

    /**
     * 已同步报告数量
     */
    private Integer syncedReportNum;
}
