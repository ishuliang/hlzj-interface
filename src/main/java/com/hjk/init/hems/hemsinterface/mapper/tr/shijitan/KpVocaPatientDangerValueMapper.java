package com.hjk.init.hems.hemsinterface.mapper.tr.shijitan;

import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpVocaPatientDangerValue;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import tk.mybatis.mapper.common.Mapper;

public interface KpVocaPatientDangerValueMapper extends Mapper<KpVocaPatientDangerValue> {
    int batchInsert(@Param("list") List<KpVocaPatientDangerValue> list);
}
