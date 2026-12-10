package com.hjk.init.hems.hemsinterface.mapper.tr.shijitan;

import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientExamItem;
import org.apache.ibatis.annotations.Param;

public interface KpVocaPatientExamItemMapper {
    Integer findKangpingPatientExamId(@Param("patientFee") int patientFee, @Param("code") String code,
                                     @Param("exam") int exam);

    int insertKangpingPatientExam(@Param("row") VocaPatientExamItem row);

    int updateKangpingPatientExam(@Param("row") VocaPatientExamItem row);

    int deleteKangpingPatientExams(@Param("patient") int patient);
}
