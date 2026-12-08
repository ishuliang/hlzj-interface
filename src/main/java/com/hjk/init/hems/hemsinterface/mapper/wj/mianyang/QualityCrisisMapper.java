package com.hjk.init.hems.hemsinterface.mapper.wj.mianyang;

import com.hjk.init.hems.hemsinterface.domain.dto.mianyang.QualityCrisisRecord;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository("mianyangQualityCrisisMapper")
public interface QualityCrisisMapper {
    List<QualityCrisisRecord> selectByPatientId(@Param("idPatient") Integer idPatient);
}
