package com.hjk.init.hems.hemsinterface.mapper.tr.shijitan;

import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpVocaPatientExamItemPictureConvert;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import tk.mybatis.mapper.common.Mapper;

public interface KpVocaPatientExamItemPictureConvertMapper extends Mapper<KpVocaPatientExamItemPictureConvert> {
    int batchInsert(List<KpVocaPatientExamItemPictureConvert> list);
}
