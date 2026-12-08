package com.hjk.init.hems.hemsinterface.mapper.tr;

import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientDangerValue;
import org.apache.ibatis.annotations.Param;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;
import java.util.Map;

/**
 * @Description:
 * @Project sync-questionnaire
 * @Copyright 2024 浙江禾连网络科技有限公司 All rights reserved.
 * @Author helian
 * @Date 2024/5/29 10:39
 * @Version V1.0
 */
public interface VocaPatientDangerValueMapper extends Mapper<VocaPatientDangerValue> {
    int batchInsert(@Param("list") List<VocaPatientDangerValue> vocaPatientDangerValueList);

    int updateSingle(VocaPatientDangerValue entity);

    int batchUpdate(@Param("list") List<VocaPatientDangerValue> vocaPatientDangerValueList);

    VocaPatientDangerValue getDangerValueByPatientIdAndDepartName(Map<String, String> param);
}
