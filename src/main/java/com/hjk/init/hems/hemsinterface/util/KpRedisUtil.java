package com.hjk.init.hems.hemsinterface.util;

import java.util.Collections;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@Profile({"shijitan", "shijitan-dev"})
public class KpRedisUtil {
    private final StringRedisTemplate redis;

    public boolean getLock(String lockKey, String value, int expireTime) {
        String lua = "if redis.call('setNx',KEYS[1],ARGV[1]) == 1 then "
                + "return redis.call('expire',KEYS[1],ARGV[2]) else return 0 end";
        return execute(lua, lockKey, value, String.valueOf(expireTime));
    }

    public boolean releaseLock(String lockKey, String value) {
        String lua = "if redis.call('get',KEYS[1]) == ARGV[1] then return redis.call('del',KEYS[1]) else return 0 end";
        return execute(lua, lockKey, value);
    }

    private boolean execute(String lua, String lockKey, String... args) {
        try {
            return Long.valueOf(1L).equals(redis.execute(new DefaultRedisScript<>(lua, Long.class),
                    Collections.singletonList(lockKey), (Object[]) args));
        } catch (RuntimeException failure) {
            log.warn("报告同步锁操作失败", failure);
            return false;
        }
    }
}
