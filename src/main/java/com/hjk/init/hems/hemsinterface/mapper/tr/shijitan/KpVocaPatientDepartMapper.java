package com.hjk.init.hems.hemsinterface.mapper.tr.shijitan;

import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientDepart;
import org.apache.ibatis.annotations.Param;

public interface KpVocaPatientDepartMapper {
    Integer findKangpingPatientDepartId(@Param("patient") int patient, @Param("depart") int depart);

    int insertKangpingPatientDepart(@Param("row") VocaPatientDepart row);

    int updateKangpingPatientDepart(@Param("row") VocaPatientDepart row);

    int deleteKangpingPatientDeparts(@Param("patient") int patient);
}
