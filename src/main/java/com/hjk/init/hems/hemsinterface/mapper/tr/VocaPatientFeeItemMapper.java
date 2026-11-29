package com.hjk.init.hems.hemsinterface.mapper.tr;

import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientFeeItem;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

public interface VocaPatientFeeItemMapper extends Mapper<VocaPatientFeeItem> {

    /**
     * 查询可用于拼装综述的收费项小结。
     * Summary 非空；按科室 DisplayOrder、收费项主键排序。
     */
    List<VocaPatientFeeItem> selectFeeItemSummaryForReview(Integer idPatient);
}
