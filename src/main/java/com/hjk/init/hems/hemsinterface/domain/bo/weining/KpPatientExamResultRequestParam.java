package com.hjk.init.hems.hemsinterface.domain.bo.weining;



import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * @author zlp
 * @description
 * @since 2025/5/14
 */
@Data
public class KpPatientExamResultRequestParam implements Serializable {
    private Integer pageSize;

    private Integer pageNum;

    private String startDate;

    private String endDate;

    // 状态：1=待初检、2=待终检、3=终检完成
    private String state;

    private List<String> patientCodes;
}
