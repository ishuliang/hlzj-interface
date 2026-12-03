package com.hjk.znzj.service;

import com.hjk.znzj.domain.tr.SysConfig;

import java.util.List;

/**
 * @author lan
 * @date 2020/8/18
 */
public interface SysConfigService {


    /**
     * 根据configKey获取配置值
     *
     * @param configKey configKey
     * @return 存在返回配置值，不存在返回null
     */
    String getConfigValue(String configKey);

    List<SysConfig> selectConfigList();

    void updateSysConfig(SysConfig sysConfig);
}
