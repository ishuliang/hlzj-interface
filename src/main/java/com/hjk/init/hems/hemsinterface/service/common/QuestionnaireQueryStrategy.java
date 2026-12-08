package com.hjk.init.hems.hemsinterface.service.common;

import com.hjk.init.hems.hemsinterface.domain.bo.HealthQuestion;

import java.util.List;

/**
 * 问卷查询策略接口
 * 不同医院可提供不同实现，通过配置文件选择对应策略
 *
 * @author zlp
 * @since 2026/7/2
 */
public interface QuestionnaireQueryStrategy {

    /**
     * 查询体检人的问卷数据
     *
     * @param patientCode 体检编号
     * @return 健康问卷列表，无数据返回空列表
     */
    List<HealthQuestion> queryHealthQuestions(String patientCode);
}
