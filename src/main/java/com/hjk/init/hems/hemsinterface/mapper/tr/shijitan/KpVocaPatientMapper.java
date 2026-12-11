package com.hjk.init.hems.hemsinterface.mapper.tr.shijitan;

import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpVocaPatient;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import tk.mybatis.mapper.common.Mapper;

public interface KpVocaPatientMapper extends Mapper<KpVocaPatient> {
    Integer findKangpingPatientId(@Param("code") String code);

    KpVocaPatient findKangpingPatientForSync(@Param("code") String code);

    int updateKangpingPatientThirdReportMd5(@Param("patientId") int patientId, @Param("md5") String md5);

    int deleteKangpingPatient(@Param("patientId") int patientId);

    int deleteKangpingPatientExamItemSigns(@Param("patientId") int patientId);

    int insertKangpingPatient(@Param("row") KpVocaPatient row);

    int updateKangpingPatient(@Param("row") KpVocaPatient row);
@Select("SELECT IS_State from vocapatient where PatientCode = #{patientCode} limit 1")
    String selectState(@Param("patientCode") String patientCode);
}
