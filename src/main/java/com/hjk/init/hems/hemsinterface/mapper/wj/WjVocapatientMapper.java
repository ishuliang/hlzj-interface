package com.hjk.init.hems.hemsinterface.mapper.wj;


import com.hjk.init.hems.hemsinterface.domain.wj.WjVocapatient;
import org.apache.ibatis.annotations.Select;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

public interface WjVocapatientMapper extends Mapper<WjVocapatient> {
    @Select("select ID_Patient from VocaPatient where PatientCode=#{patientCode}")
    Integer selectIdPatientByPatientCode(String patientCode);

    @Select("select ID_Patient from VocaPatient where PatientCode=#{patientCode}")
    List<Integer> selectIdPatientsByPatientCode(String patientCode);
}
