package com.hjk.init.hems.hemsinterface.mapper.tr.shijitan;

import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpVocaPatientConclusion;
import org.apache.ibatis.annotations.Param;

public interface KpVocaPatientConclusionMapper {
    Integer findKangpingConclusionId(@Param("patient") int patient, @Param("name") String name,
                                    @Param("suggest") String suggest);

    int insertKangpingConclusion(@Param("row") KpVocaPatientConclusion row);

    int updateKangpingConclusion(@Param("row") KpVocaPatientConclusion row);

    int deleteKangpingConclusions(@Param("patient") int patient);
}
