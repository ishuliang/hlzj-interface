package com.hjk.init.hems.hemsinterface.mapper.tr;

import com.hjk.init.hems.hemsinterface.domain.dto.ExamCheckData;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientExamItem;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

public interface VocaPatientExamItemMapper extends Mapper<VocaPatientExamItem> {

    /**
     * 根据患者id查询需要校验的检查数据
     * @param idPatient
     * @return
     */
    List<ExamCheckData> selectCheckDataByPatientCode(Integer idPatient);
}
