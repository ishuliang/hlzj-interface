package com.hjk.init.hems.hemsinterface.mapper.tr.shijitan;

import com.hjk.init.hems.hemsinterface.domain.tr.DictExamItem;
import org.apache.ibatis.annotations.Param;

public interface KpDictExamItemMapper {
    Integer findKangpingExamId(@Param("depart") int depart, @Param("code") String code);

    int insertKangpingExam(@Param("row") DictExamItem row);
}
