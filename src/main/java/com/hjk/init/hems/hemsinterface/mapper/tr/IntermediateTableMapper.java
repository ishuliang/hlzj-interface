package com.hjk.init.hems.hemsinterface.mapper.tr;

import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.QuestionnaireMappingDTO;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.QuestionnaireValueMappingDTO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * @author zlp
 * @description
 * @since 2026/8/20
 */

@Mapper
public interface IntermediateTableMapper {

    // 天方达问卷字段映射中间表关系查询
    List<QuestionnaireMappingDTO> selectQuestionnaireMappings();

    // 天方达问卷答案值域映射查询（答案编码 -> 中文）
    List<QuestionnaireValueMappingDTO> selectQuestionnaireValueMappings();

}
