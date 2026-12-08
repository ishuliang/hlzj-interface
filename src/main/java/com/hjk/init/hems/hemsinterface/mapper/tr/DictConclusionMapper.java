package com.hjk.init.hems.hemsinterface.mapper.tr;


import com.hjk.init.hems.hemsinterface.domain.tr.DictConclusion;
import org.apache.ibatis.annotations.Param;
import tk.mybatis.mapper.additional.insert.InsertListMapper;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

public interface DictConclusionMapper extends Mapper<DictConclusion>, InsertListMapper<DictConclusion> {

    int updateSingle(DictConclusion dictConclusion);

    int updateSevereLevel(DictConclusion dictConclusion);

    int updateBatch(@Param("updateDictConclusions") List<DictConclusion> updateDictConclusions);
}
