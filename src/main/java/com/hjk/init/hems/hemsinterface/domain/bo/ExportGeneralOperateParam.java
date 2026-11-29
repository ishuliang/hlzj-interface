package com.hjk.init.hems.hemsinterface.domain.bo;

import lombok.Data;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName ExportGeneralOperateParam.java
 * @Description 导出主检操作记录日志参数
 * @createTime 2024年07月03日 13:02:00
 */
@Data
public class ExportGeneralOperateParam {

    /**
     * 开始时间
     */
    private String startTime;

    /**
     * 结束时间
     */
    private String endTime;
}
