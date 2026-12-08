package com.hjk.init.hems.hemsinterface.mapper.tr;



import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientDepart;
import org.apache.ibatis.annotations.Select;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

public interface VocaPatientDepartMapper extends Mapper<VocaPatientDepart> {


    @Select("SELECT count(ID_PatientDepart) FROM VocaPatientDepart where ID_Patient = #{idPatient} and IS_State != 2 and ID_Depart != 26")
    Integer selectIsAllAudit(Integer idPatient);


    /**
     * 查询科室 按照排序号升序
     * @param idPatient
     * @return
     */
    List<VocaPatientDepart> selectByIdPatientWithOrder(Integer idPatient);

    /**
     * 查询可用于拼装综述的分科小结（IS_State in 1,2）
     */
    List<VocaPatientDepart> selectDepartSummaryForReview(Integer idPatient);
}
