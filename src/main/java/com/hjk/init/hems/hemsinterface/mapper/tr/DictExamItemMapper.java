package com.hjk.init.hems.hemsinterface.mapper.tr;


import com.hjk.init.hems.hemsinterface.domain.tr.DictExamItem;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

public interface DictExamItemMapper extends Mapper<DictExamItem> {

    @Select("select count(*) from DictExamItem dei \n" +
            "inner join DictFee_Exam dfe on dei.ID_ExamItem = dfe.ID_ExamItem\n" +
            "inner join DictFeeItem dfi on dfi.ID_FeeItem = dfe.ID_FeeItem\n" +
            "where dei.ExamItemName = \"${examItemName}\" and dei.ID_Depart = #{idDepart} and dfi.ID_FeeItem = #{idFeeItem}")
    Integer selectCountByDeptAndFeeAndExam(@Param("idDepart") Integer idDepart, @Param("idFeeItem") Integer idFeeItem, @Param("examItemName") String examItemName);


    @Select("select " +
            "dei.ID_ExamItem as idExamItem,\n" +
            "dei.ExamItemName as examItemName " +
            "from DictExamItem dei \n" +
            "inner join DictFee_Exam dfe on dei.ID_ExamItem = dfe.ID_ExamItem\n" +
            "inner join DictFeeItem dfi on dfi.ID_FeeItem = dfe.ID_FeeItem\n" +
            "where dei.ExamItemName = \"${examItemName}\" and dei.ID_Depart = ${idDepart} and dfi.ID_FeeItem = ${idFeeItem}")
    List<DictExamItem> selectByDeptAndFeeAndExam(@Param("idDepart") Integer idDepart, @Param("idFeeItem") Integer idFeeItem, @Param("examItemName") String examItemName);


}
