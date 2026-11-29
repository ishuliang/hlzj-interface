package com.hjk.init.hems.hemsinterface.mapper.tr;

import com.hjk.init.hems.hemsinterface.domain.dto.DictQuestionnaireDTO;
import com.hjk.init.hems.hemsinterface.domain.tr.TrHmYwJkwjjg;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import tk.mybatis.mapper.common.Mapper;
import tk.mybatis.mapper.common.special.InsertListMapper;

import java.util.List;

public interface TrHmYwJkwjjgMapper extends Mapper<TrHmYwJkwjjg>, InsertListMapper<TrHmYwJkwjjg> {

    /**
     * 获取患者编号没有问卷的数据
     *
     * @return
     */
    List<String> getPatientThirdCode();


    /**
     * 查询问卷遗漏问题
     * @param patientCode
     * @return
     */
    List<DictQuestionnaireDTO> selectNotHasWjData(@Param("patientCode") String patientCode);

    /**
     * 查询问卷问题选项
     * @param questionName
     * @return
     */
    List<String> selectQuestionnaireOptions(@Param("questionName") String questionName);

    @Delete("DELETE from VocapatientSSMdetail where id_patientSSM in (select id_patientSSM from VocapatientSSM where PatientCode = #{patientCode});")
    Integer deleteSSMDetail(@Param("patientCode") String patientCode);

    @Delete("DELETE from VocapatientSSM where PatientCode = #{patientCode};")
    Integer deleteSSM(@Param("patientCode") String patientCode);

    @Select("select DISTINCT id_sub from VocapatientSSMdetail WHERE choice_name is null")
    List<Integer> selectSubIdsChoiceIsNull();

    @Select("select DISTINCT WJJG00 from HM_YW_JKWJJG where WJXM00 in (select sub_name from SSM_Pro_subject where id_sub = #{subId})")
    List<String> selectChoiceBySubId(Integer subId);

    @Select("select DISTINCT WJJG00 from HM_YW_JKWJJG where WJXM00 like concat('%',#{subName},'%')")
    List<String> selectChoiceBySubName(String subName);
}