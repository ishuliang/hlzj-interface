package com.hjk.init.hems.hemsinterface.domain.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName ExamItemCheckUrl.java
 * @Description TODO
 * @createTime 2024年03月13日 17:55:00
 */
@Data
public class ExamItemCheckUrl implements Serializable {

    /**
     * 检查项结果文件链接
     */
    private String examCheckFileUrl;

    /**
     * 检查项结果文件名称
     */
    private String examCheckFileName;

    /**
     * 检查项结果文件类型0 :未知1:图片2:pdf
     */
    private String examCheckFileType;
}
