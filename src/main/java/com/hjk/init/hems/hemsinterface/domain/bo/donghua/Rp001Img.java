package com.hjk.init.hems.hemsinterface.domain.bo.donghua;

import lombok.Data;

import java.io.Serializable;

/** RP001 imgList 元素：影像/图片 */
@Data
public class Rp001Img implements Serializable {
    private static final long serialVersionUID = 1L;
    private String imgpath_str1;
    private Integer ftpmode;
    private Integer resolution;
    private Integer rotationAngle;
}
