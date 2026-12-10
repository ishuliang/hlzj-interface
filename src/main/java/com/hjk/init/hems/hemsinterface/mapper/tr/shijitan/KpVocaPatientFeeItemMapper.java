package com.hjk.init.hems.hemsinterface.mapper.tr.shijitan;

import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientFeeItem;
import org.apache.ibatis.annotations.Param;

public interface KpVocaPatientFeeItemMapper {
    Integer findKangpingPatientFeeId(@Param("patient") int patient, @Param("depart") int depart,
                                    @Param("fee") int fee);

    int insertKangpingPatientFee(@Param("row") VocaPatientFeeItem row);

    int updateKangpingPatientFee(@Param("row") VocaPatientFeeItem row);

    int deleteKangpingPatientFees(@Param("patient") int patient);
}
