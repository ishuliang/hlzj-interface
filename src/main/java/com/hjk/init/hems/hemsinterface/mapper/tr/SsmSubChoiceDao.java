package com.hjk.init.hems.hemsinterface.mapper.tr;


import com.hjk.init.hems.hemsinterface.domain.dto.ssm.SsmProblemUpdateResponse;
import com.hjk.init.hems.hemsinterface.domain.tr.SsmSubChoice;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

/**
 * @Package： com.helian.selfhelp.project.selfhelpmanagment.dao
 * @Class： SsmSubChoiceDao
 * @Description： SsmSubChoiceDao
 * @Author： dcd
 * @Date：Created in 2021/7/20 2:42 下午
 */
public interface SsmSubChoiceDao extends Mapper<SsmSubChoice> {


    @Select("select choice_name from SSM_Sub_Choice where id_sub = #{subId}")
    List<String> selectChoiceNameBySubId(Integer subId);

    @Select("select max(cast(DisplayOrder as int)) from SSM_Sub_Choice where id_sub = #{subId}")
    Integer selectMaxOrderBySubId(Integer subId);
}
