package com.hjk.init.hems.hemsinterface.mapper.wj.oceanbase;

import com.hjk.init.hems.hemsinterface.mapper.wj.common.SyncExamDataMapper;
import org.springframework.stereotype.Repository;

/**
 * OceanBase 体软数据库的 SyncExamDataMapper。
 * <p>
 * 继承 common.SyncExamDataMapper 的全部方法签名，通过 XML 中的 OceanBase/MySQL 方言 SQL 提供实现。
 * </p>
 */
@Repository("oceanBaseExamDataMapper")
public interface ObSyncExamDataMapper extends SyncExamDataMapper {
    // 所有方法继承自 common.SyncExamDataMapper，XML 实现位于 mapper/wj/oceanbase/SyncExamDataMapper.xml
}
