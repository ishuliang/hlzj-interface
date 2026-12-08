package com.hjk.init.hems.hemsinterface.domain.bo;

import java.util.List;
import lombok.Getter;
import lombok.Setter;

/** 数据拉取保留分页及体检编号筛选，报告编号查询继续使用精简后的公共入参。 */
@Getter
@Setter
public class QueryPatientExamDataRequest extends QueryPatientCodeRequest {
    private Integer pageNum;
    private Integer pageSize;
    private List<String> patientCodes;
}
