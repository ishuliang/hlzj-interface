package com.hjk.init.hems.hemsinterface.domain.dto;

import com.hjk.init.hems.hemsinterface.exceptions.MyBusinessException;
import lombok.Data;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName SyncReportInfo.java
 * @Description 主检同步报告信息
 * @createTime 2025年05月22日 10:57:00
 */
@Data
public class GeneralSyncReportInfoDTO {

    /**
     * 体检id
     */
    private Integer idPatient;

    /**
     * 体检编号
     */
    private String patientCode;

    /**
     * 报告状态 分检中、初检中、已初检、终检中、已终检
     */
    private String reportStatus;

    /**
     * 操作类型：初检打回分科、开始初检、完成初检、终审退回初检、开始终检、完成终检
     */
    private String operateType;

    /**
     * 操作人
     */
    private String operateId;


    /**
     * 报告状态
     * @return
     */
    public String getReportStatus() {
        switch (operateType) {
            case "初检打回分科":
                return "分检中";
            case "开始初检":
                return "初检中";
            case "完成初检":
                return "已初检";
            case "终审退回初检":
                return "终检中";
            case "开始终检":
                return "终检中";
            case "完成终检":
                return "已终检";
            default:
                throw new MyBusinessException(-1,"Invalid operate type: " + operateType);
        }
    }

}
