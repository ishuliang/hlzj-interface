package com.hjk.init.hems.hemsinterface.mapper.tr;


import com.hjk.init.hems.hemsinterface.domain.dto.SyncTaskMonitor;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

/**
 * @Description:
 * @Project hjk_copy
 * @Copyright 2025 浙江禾连网络科技有限公司 All rights reserved.
 * @Author zilin
 * @Date 2025/3/26 11:23
 * @Version V1.0
 */

public interface SyncTaskMonitorMapper extends Mapper<SyncTaskMonitor> {
    int insertSingle(SyncTaskMonitor item);
    int updateSingle(SyncTaskMonitor item);
    int insertList(List<SyncTaskMonitor> list);
    int updateList(List<SyncTaskMonitor> list);
}
