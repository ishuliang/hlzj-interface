package com.hjk.init.hems.hemsinterface.mapper.wj.oceanbase;

import com.hjk.init.hems.hemsinterface.domain.wj.WjViewDangerValueCommon;
import com.hjk.init.hems.hemsinterface.mapper.wj.common.WjViewDangerValueMapper;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

/**
 * OceanBase 体软数据库的 WjViewDangerValueMapper。
 * <p>
 * 继承 common.WjViewDangerValueMapper 的全部方法签名。
 * </p>
 */
@Repository("oceanBaseWjViewDangerValueMapper")
public interface ObWjViewDangerValueMapper extends WjViewDangerValueMapper , Mapper<WjViewDangerValueCommon> {
    // 所有方法继承自 common.WjViewDangerValueMapper
}
