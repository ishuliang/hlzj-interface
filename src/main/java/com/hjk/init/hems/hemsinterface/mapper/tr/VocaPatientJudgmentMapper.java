package com.hjk.init.hems.hemsinterface.mapper.tr;


import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientJudgment;
import org.apache.ibatis.annotations.Param;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

public interface VocaPatientJudgmentMapper extends Mapper<VocaPatientJudgment> {
    List<VocaPatientJudgment> selectByMaxFinalExamTimeAndIdPatients(@Param("idPatients") List<Integer> idPatients);

    Integer selectAllRejectReasonsCount(Integer operateId);
}