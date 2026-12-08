package com.hjk.init.hems.hemsinterface.domain.tr;

import lombok.Data;

import javax.persistence.*;

/**
 * 历年分科数据更新任务表：一条记录 = 一个待更新的体检号
 *
 * @author zlp
 */
@Data
@Table(name = "CalendarDepartUpdateTask")
public class CalendarDepartUpdateTask {

    @Id
    @Column(name = "Id", insertable = false)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    /**
     * 本地体检人ID（VocaPatient.ID_Patient）
     */
    @Column(name = "IdPatient")
    private Integer idPatient;

    /**
     * 体检号（VocaPatient.PatientCode）
     */
    @Column(name = "PatientCode")
    private String patientCode;

    /**
     * 是否已更新：0-未更新，1-已更新
     */
    @Column(name = "IsUpdated")
    private Integer isUpdated;

    /**
     * 连续失败次数
     */
    @Column(name = "FailCount")
    private Integer failCount;

    /**
     * 最近一次结果/失败原因
     */
    @Column(name = "Message")
    private String message;

    /**
     * 更新完成时间
     */
    @Column(name = "UpdateTime")
    private String updateTime;
}
