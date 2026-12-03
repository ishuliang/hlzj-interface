package com.hjk.znzj.mapper.tr;


import com.hjk.znzj.domain.tr.SysConfig;
import tk.mybatis.mapper.common.Mapper;

public interface SysConfigMapper extends Mapper<SysConfig> {

    void updateSysConfig(SysConfig sysConfig);
}