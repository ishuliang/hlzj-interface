package com.hjk.init.hems.hemsinterface.domain.dto.view;

import lombok.Data;

/**
 * @Description:
 * @Project hjk
 * @Copyright 2025 浙江禾连网络科技有限公司 All rights reserved.
 * @Author zilin
 * @Date 2025/2/12 17:57
 * @Version V1.0
 */
@Data
public class ReportViewExamItemPicture {

    /**
     * 检查项业务id
     */
    private Integer idPatientExamItem;

    /**
     * 体检人id
     */
    private Integer idPatient;

    /**
     * 体检项目id
     */
    private Integer idExamItem;

    /**
     * 体检科室id
     */
    private Integer idDepart;

    //检查项结果文件
    private String examCheckFile;

    //检查项结果文件类型 0-未知 1-二进制图片 2-二进制pdf 3-ftp链接 4-http链接
    private String examCheckFileType;

}
