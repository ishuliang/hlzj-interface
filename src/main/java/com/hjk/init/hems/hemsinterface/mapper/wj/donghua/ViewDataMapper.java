package com.hjk.init.hems.hemsinterface.mapper.wj.donghua;

import com.hjk.init.hems.hemsinterface.domain.bo.donghua.QuestionnaireViewData;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * @author zlp
 * @description
 * @since 2026/6/5
 */
@Repository("donghuaViewDataMapper")
public interface ViewDataMapper {

    List<QuestionnaireViewData> queryQuestionnaireData();
}
