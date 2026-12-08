package com.hjk.init.hems.hemsinterface.mapper.tr;



import com.hjk.init.hems.hemsinterface.domain.tr.ThirdDictConclusion;
import org.apache.ibatis.annotations.Param;
import tk.mybatis.mapper.additional.insert.InsertListMapper;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

public interface ThirdDictConclusionMapper extends Mapper<ThirdDictConclusion>, InsertListMapper<ThirdDictConclusion> {

}
