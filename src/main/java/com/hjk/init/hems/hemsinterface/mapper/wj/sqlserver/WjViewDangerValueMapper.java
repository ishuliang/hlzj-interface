package com.hjk.init.hems.hemsinterface.mapper.wj.sqlserver;

import com.hjk.init.hems.hemsinterface.domain.wj.WjViewDangerValueCommon;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

/**
 * @Description:
 * @Project sync-questionnaire
 * @Copyright 2024 浙江禾连网络科技有限公司 All rights reserved.
 * @Author helian
 * @Date 2024/5/29 10:09
 * @Version V1.0
 */
@Repository("sqlserverWjViewDangerValueMapper")
public interface WjViewDangerValueMapper extends Mapper<WjViewDangerValueCommon> {

    /**
     * 根据用户编码查询异常信息
     * @param patientCode 用户编码
     * @return 异常信息列表
     */
    List<WjViewDangerValueCommon> selectDangerByPatientCode(String patientCode);

}
