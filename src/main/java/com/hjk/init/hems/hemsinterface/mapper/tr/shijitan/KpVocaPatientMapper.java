package com.hjk.init.hems.hemsinterface.mapper.tr.shijitan;

import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpVocaPatient;
import org.apache.ibatis.annotations.Param;

public interface KpVocaPatientMapper {
    Integer findKangpingPatientId(@Param("code") String code);

    int insertKangpingPatient(@Param("row") KpVocaPatient row);

    int updateKangpingPatient(@Param("row") KpVocaPatient row);
}
