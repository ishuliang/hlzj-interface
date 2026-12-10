package com.hjk.init.hems.hemsinterface.service.shijitan.kangping;

import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpSysConfig;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpSysConfigMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Profile({"shijitan", "shijitan-dev"})
public class KpSysConfigService {
    private final KpSysConfigMapper sysConfigMapper;

    public String getConfigValue(String configKey) {
        KpSysConfig query = new KpSysConfig();
        query.setConfigKey(configKey);
        KpSysConfig row = sysConfigMapper.selectOne(query);
        return row == null ? null : row.getConfigValue();
    }
}
