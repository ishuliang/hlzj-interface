package com.hjk.znzj.service.impl;

import com.hjk.znzj.domain.tr.SysConfig;
import com.hjk.znzj.mapper.tr.SysConfigMapper;
import com.hjk.znzj.service.SysConfigService;
import com.hjk.znzj.util.RedisUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.List;

/**
 * @author lan
 * @date 2020/8/18
 */
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name = "kangping.data-entry.enabled", havingValue = "true")
@Service
@Slf4j
public class SysConfigServiceImpl implements SysConfigService {

    @Autowired
    private SysConfigMapper sysConfigMapper;

    @Autowired
    private RedisUtil redisUtil;

    @Value("${spring.hospital:helian}")
    private String hospital;

    private String keyPrefix;
    public final static String SYS_CONFIG = "hems:sys:config:";

    @PostConstruct
    private void init() {
        this.keyPrefix = SYS_CONFIG + hospital + ":";
    }

    @Override
    public List<SysConfig> selectConfigList() {
        return sysConfigMapper.select(new SysConfig());
    }

    @Override
    public void updateSysConfig(SysConfig sysConfig) {
        SysConfig entity = sysConfigMapper.selectByPrimaryKey(sysConfig.getIdConfig());
        if (entity == null) {
            log.error("数据不存在，{}：{}", sysConfig.getIdConfig(), sysConfig.getConfigName(), sysConfig.getConfigKey());
        }
        String key = keyPrefix + entity.getConfigKey();
        redisUtil.del(key);
        sysConfigMapper.updateSysConfig(sysConfig);
        redisUtil.del(key);
    }

    @Override
    public String getConfigValue(String configKey) {
        SysConfig sysConfig = new SysConfig();
        sysConfig.setConfigKey(configKey);
        String key = keyPrefix + configKey;
        log.info("【getConfigValue】configKey={}，redisKey={}", configKey, key);
        String value  = (String) redisUtil.get(key);
        if (value != null || redisUtil.hasKey(key)){
            log.info("【getConfigValue】从Redis获取，value={}", value);
            return value;
        }

        SysConfig config = sysConfigMapper.selectOne(sysConfig);
        log.info("【getConfigValue】从DB查询，config={}，configValue={}", config, config != null ? config.getConfigValue() : null);
        if (config != null) {
            value = config.getConfigValue();
        }
        redisUtil.set(key, value);
        log.info("【getConfigValue】最终返回，value={}", value);
        return value;
    }
}
