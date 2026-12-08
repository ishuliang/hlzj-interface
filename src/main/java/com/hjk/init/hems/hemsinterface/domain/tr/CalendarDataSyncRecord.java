package com.hjk.init.hems.hemsinterface.domain.tr;

import lombok.Data;

import javax.persistence.*;

/**
 * @author zlp
 * @description
 * @since 2025/5/28
 */

@Data
@Table(name = "CalendarDataSyncRecord")
public class CalendarDataSyncRecord {

    @Id
    @Column(name = "Id", insertable = false)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    /**
     * 终审日期
     */
    @Column(name = "FinalExamDate")
    private String finalExamDate;

    /**
     * 原报告数量
     */
    @Column(name = "OriginalReportNum")
    private Integer originalReportNum;

    /**
     * 已同步报告数量
     */
    @Column(name = "SyncedReportNum")
    private Integer syncedReportNum;

    /**
     * 状态：0未开始，1-成功，2失败，3-部分成功
     */
    @Column(name = "Success")
    private Integer success;

    /**
     * 错误信息
     */
    @Column(name = "Message")
    private String message;
    /**
     * 失败的体检号
     */
    @Column(name = "FailPatientCodes")
    private String failPatientCodes;
}
