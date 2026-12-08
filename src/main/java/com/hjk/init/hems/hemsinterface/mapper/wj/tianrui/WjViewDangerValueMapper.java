package com.hjk.init.hems.hemsinterface.mapper.wj.tianrui;

import com.hjk.init.hems.hemsinterface.domain.wj.WjViewDangerValue;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

import java.util.Map;

/**
 * @Description:
 * @Project sync-questionnaire
 * @Copyright 2024 浙江禾连网络科技有限公司 All rights reserved.
 * @Author helian
 * @Date 2024/5/29 10:09
 * @Version V1.0
 */
@Repository("tianruiWjViewDangerValueMapper")
public interface WjViewDangerValueMapper extends Mapper<WjViewDangerValue> {

    void initialInspectionRejection(Map map);
}
