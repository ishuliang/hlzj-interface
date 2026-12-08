package com.hjk.init.hems.hemsinterface.mapper.tr.shijitan;

import com.hjk.init.hems.hemsinterface.domain.tr.DictDepart;
import org.apache.ibatis.annotations.Param;

public interface KpDictDepartMapper {
    Integer findKangpingDepartId(@Param("code") String code);

    int insertKangpingDepart(@Param("row") DictDepart row);
}
