package com.hjk.init.hems.hemsinterface.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName DemonstrationFeeItem.java
 * @Description 影像图片信息
 * @createTime 2024年03月06日 10:32:00
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class DemonstrationDepartPic {

    /**
     * 客户编号
     */
    private String patientCode;

    /**
     * 科室id
     */
    private String departId;

    /**
     * 文件类型 1=图片
     */
    private String fileType;

    /**
     * 地址类型
     */
    private String fileAddress;


}
