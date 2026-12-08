package com.hjk.init.hems.hemsinterface.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.Column;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;

/**
 * @Description:
 * @Project hjk_copy
 * @Copyright 2025 浙江禾连网络科技有限公司 All rights reserved.
 * @Author zilin
 * @Date 2025/3/26 11:24
 * @Version V1.0
 */
@Table(name = "SyncTaskMonitor")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SyncTaskMonitor {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "taskID", insertable = false)
    private Integer taskID;

    @Column(name = "taskName")
    private String taskName;

    @Column(name = "startTime")
    private String startTime;

    @Column(name = "endTime")
    private String endTime;

    @Column(name = "status")
    private String status;

    @Column(name = "note")
    private String note;

    @Column(name = "updateTime")
    private String updateTime;

}
