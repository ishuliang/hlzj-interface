package com.hjk.znzj.mapper.tr;

import com.hjk.znzj.domain.tr.VocaPatientExamItemPictureConvert;
import tk.mybatis.mapper.common.Mapper;
import tk.mybatis.mapper.common.special.InsertListMapper;

import java.util.List;

public interface VocaPatientExamItemPictureConvertMapper extends Mapper<VocaPatientExamItemPictureConvert>, InsertListMapper<VocaPatientExamItemPictureConvert> {

    /**
     * 批量插入
     * @param list
     * @return
     */
    int batchInsert(List<VocaPatientExamItemPictureConvert> list);
}