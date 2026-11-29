package com.hjk.init.hems.hemsinterface.domain.dto;

import lombok.Data;

import java.util.List;
import java.util.Objects;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName DictQuestionnaireDTO.java
 * @Description TODO
 * @createTime 2024年10月31日 16:32:00
 */
@Data
public class DictQuestionnaireDTO {

    /**
     * 问题
     */
    private String questionName;

    /**
     * 类别
     */
    private String category;

    /**
     * 选项
     */
    private List<String> options;

    @Override
    public boolean equals(Object o) {

        if (o == null || getClass() != o.getClass()) return false;

        DictQuestionnaireDTO that = (DictQuestionnaireDTO) o;

        if (!Objects.equals(questionName, that.questionName)) return false;
        if (!Objects.equals(category, that.category)) return false;
        return Objects.equals(options, that.options);
    }

    @Override
    public int hashCode() {
        int result = questionName != null ? questionName.hashCode() : 0;
        result = 31 * result + (category != null ? category.hashCode() : 0);
        return result;
    }
}
