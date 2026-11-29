package com.hjk.init.hems.hemsinterface.mapper.tr;

import com.hjk.init.hems.hemsinterface.domain.dto.DepartUrl;
import com.hjk.init.hems.hemsinterface.domain.tr.DictDepart;
import org.apache.ibatis.annotations.Select;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

public interface DictDepartMapper extends Mapper<DictDepart> {


    /**
     * 根据科室名称查询科室信息
     * @param departName
     * @return
     */
    @Select("select ID_Depart as idDepart,* from dictdepart where DepartName = #{departName}")
    DictDepart selectByDepartName(String departName);

    @Select("select ID_Depart from DictDepart where DepartType in ('LIS','PACS')")
    List<Integer> selectLisPacsDepartIds(Integer idDepart);
    @Select("select * from DictDeptUrl")
    List<DepartUrl> selectDepartUrl();
}
