package com.hjk.init.hems.hemsinterface.mapper.tr;

import com.hjk.init.hems.hemsinterface.domain.dto.ai.DictAiFeeSplitRuleGroup;
import com.hjk.init.hems.hemsinterface.domain.tr.DictAiFeeSplitItem;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

/**
 * 收费项 AI 拆分映射 Mapper（tr 数据源）。
 */
public interface DictAiFeeSplitItemMapper extends Mapper<DictAiFeeSplitItem> {

    /**
     * 按「科室 + 组合指纹」聚合出「规则兜底」的组合，供预热任务升级为 AI 结果。
     *
     * <p>只读映射表本身，不碰业务表；升级成功后这些行的 Source 变 ai，下轮自然不再命中。</p>
     */
    @Select("SELECT ID_Depart AS idDepart, DetailKey AS detailKey, "
            + "MIN(RawFeeName) AS rawFeeName, MIN(ID) AS minId "
            + "FROM DictAiFeeSplitItem "
            + "WHERE Source = 'rule' AND IsValid = 1 AND ID > #{cursor} "
            + "GROUP BY ID_Depart, DetailKey "
            + "ORDER BY MIN(ID) ASC "
            + "LIMIT #{limit}")
    List<DictAiFeeSplitRuleGroup> selectRuleGroups(@Param("cursor") long cursor, @Param("limit") int limit);
}
