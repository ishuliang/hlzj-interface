package com.hjk.init.hems.hemsinterface.mapper.wj.tiaoding;

import com.hjk.init.hems.hemsinterface.domain.bo.tiaoding.QuestionnaireViewData;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * @author zlp
 * @description
 * @since 2026/6/5
 */
@Repository("tiaodingViewDataMapper")
public interface ViewDataMapper {

    List<QuestionnaireViewData> queryQuestionnaireData();
}
