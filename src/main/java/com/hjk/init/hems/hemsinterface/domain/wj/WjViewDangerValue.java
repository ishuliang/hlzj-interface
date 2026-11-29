package com.hjk.init.hems.hemsinterface.domain.wj;

import lombok.Data;

import javax.persistence.Column;
import javax.persistence.Table;

/**
 * @Description:
 * @Project sync-questionnaire
 * @Copyright 2024 浙江禾连网络科技有限公司 All rights reserved.
 * @Author helian
 * @Date 2024/5/29 10:09
 * @Version V1.0
 */
@Table(name = "VW_ESI_HMHIS_ZJWJZ0")
@Data
public class WjViewDangerValue {
    /**
     * 天瑞用户编码
     */
    @Column(name = "idPatient")
    private String idPatient;

    /**
     * 科室名称
     */
    @Column(name = "departName")
    private String departName;

    /**
     * 上报内容
     */
    @Column(name = "dangerDescription")
    private String dangerDescription;

    /**
     * 建议
     */
    @Column(name = "suggest")
    private String suggest;

    /**
     * 上报时间
     */
    @Column(name = "createTime")
    private String createTime;
}
