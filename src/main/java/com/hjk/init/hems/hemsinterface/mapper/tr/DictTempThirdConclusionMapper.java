package com.hjk.init.hems.hemsinterface.mapper.tr;

import org.apache.ibatis.annotations.Select;
import tk.mybatis.mapper.common.Mapper;
import tk.mybatis.mapper.common.special.InsertListMapper;

/**
 * DictTempThirdConclusionMapper interface
 */
public interface DictTempThirdConclusionMapper extends Mapper<DictTempThirdConclusion>, InsertListMapper<DictTempThirdConclusion> {

    /**
     * insertReturnId method
     * @param dictTempThirdConclusion
     * @return int
     */
    int insertReturnId(DictTempThirdConclusion dictTempThirdConclusion);

    @Select("select max(id) from DictTempThirdConclusion where id >= 50000000")
    Integer selectMaxId();

    @Select("select max(id) from DictTempThirdConclusion where id < 50000000 and id >= 20000000")
    Integer selectNormalMaxId();

    void insertWithId(DictTempThirdConclusion dictTempThirdConclusion);
}
