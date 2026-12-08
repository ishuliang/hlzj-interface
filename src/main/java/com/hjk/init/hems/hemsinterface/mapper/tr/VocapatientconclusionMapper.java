package com.hjk.init.hems.hemsinterface.mapper.tr;

import com.hjk.init.hems.hemsinterface.domain.dto.GeneralConclusionDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.TianRuiGeneralReport;
import com.hjk.init.hems.hemsinterface.domain.tr.Vocapatientconclusion;
import org.apache.ibatis.annotations.Param;
import tk.mybatis.mapper.common.Mapper;
import tk.mybatis.mapper.common.special.InsertListMapper;

import java.util.List;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName VocapatientconclusionMapper.java
 * @Description TODO
 * @createTime 2024年05月29日 16:17:00
 */
public interface VocapatientconclusionMapper extends Mapper<Vocapatientconclusion>, InsertListMapper<Vocapatientconclusion> {

    /**
     * 根据idPatient查询天瑞需要的报告信息
     * @param idPatients
     * @return
     */
    List<TianRuiGeneralReport> selectTianRuiGeneralReports(@Param("idPatients") List<Integer> idPatients);



    /**
     * 根据idPatient查询报告信息
     * @param idPatients
     * @return
     */
    List<GeneralConclusionDTO> selectGeneralReports(@Param("idPatients") List<Integer> idPatients);
}
