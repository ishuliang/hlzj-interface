package com.hjk.init.hems.hemsinterface.mapper.tr;


import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientMedicalHistory;
import org.apache.ibatis.annotations.Param;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

public interface VocaPatientMedicalHistoryMapper extends Mapper<VocaPatientMedicalHistory> {

    int batchInsert(@Param("list") List<VocaPatientMedicalHistory> list);

    VocaPatientMedicalHistory getLatest(@Param("idPatient") Integer idPatient, @Param("typeId") Integer typeId);

    List<VocaPatientMedicalHistory> findByIdPatient(@Param("idPatient")Integer idPatient);

}