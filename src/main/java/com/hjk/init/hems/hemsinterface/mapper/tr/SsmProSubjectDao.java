package com.hjk.init.hems.hemsinterface.mapper.tr;


import com.hjk.init.hems.hemsinterface.domain.dto.ssm.SsmProSubjectVo;
import com.hjk.init.hems.hemsinterface.domain.dto.ssm.SsmSubChoiceVo;
import com.hjk.init.hems.hemsinterface.domain.tr.SsmProSubject;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

/**
 * @Package： com.helian.selfhelp.project.selfhelpmanagment.dao
 * @Class： SsmProSubjectDao
 * @Description： SsmProSubjectDao
 * @Author： dcd
 * @Date：Created in 2021/7/20 2:42 下午
 */
public interface SsmProSubjectDao extends Mapper<SsmProSubject> {



    /**
     * 根据问卷id获取选项
     * @param idSub
     * @return
     */
    @Select("select id_choice as idChoice, choice_name as choiceName  from ssm_sub_choice where id_sub = #{idSub}")
    List<SsmSubChoiceVo> getChoiceBySubId(Integer idSub);
}
