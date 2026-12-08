package com.hjk.init.hems.hemsinterface.mapper.tr.shijitan;

import com.hjk.init.hems.hemsinterface.domain.tr.DictFeeItem;
import org.apache.ibatis.annotations.Param;

public interface KpDictFeeItemMapper {
    Integer findKangpingFeeId(@Param("depart") int depart, @Param("code") String code);

    int insertKangpingFee(@Param("row") DictFeeItem row);
}
