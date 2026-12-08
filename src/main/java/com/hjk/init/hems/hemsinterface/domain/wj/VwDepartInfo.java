package com.hjk.init.hems.hemsinterface.domain.wj;

import lombok.Data;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName VwDepartInfo.java
 * @Description 天瑞视图问卷
 * @createTime 2024年06月13日 10:40:00
 */
@Data
public class VwDepartInfo {

    /**
     * BMBHOO 科室编号
     */
    private String departId;

    /**
     * BMMCOO 科室名称
     */
    private String departName;

    /**
     * PXXHOO 报告科室序号
     */
    private String reportDepartOrder;

    /**
     * YXBZOO 科室状态 1=正常 0=停用
     */
    private String departStatus;
}
