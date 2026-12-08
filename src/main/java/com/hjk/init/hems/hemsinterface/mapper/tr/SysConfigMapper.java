package com.hjk.init.hems.hemsinterface.mapper.tr;


import com.hjk.init.hems.hemsinterface.domain.tr.SysConfig;
import tk.mybatis.mapper.common.Mapper;

public interface SysConfigMapper extends Mapper<SysConfig> {

    void updateSysConfig(SysConfig sysConfig);
}