package com.newzkl.platform.base.common.core.redis.duplicate;

import com.newzkl.platform.base.common.ddd.model.duplicate.DuplicationCheckStore;
import lombok.RequiredArgsConstructor;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * 重复提交占位存储 Redis 实现
 *
 * <p>{@code setIfAbsent} 原子占位, 占位失败即窗口内已有相同请求。key 的拼装模型
 * (web 端点 / 方法级) 由调用方负责, 此处只管存取</p>
 *
 * @author KC
 */
@Component
@RequiredArgsConstructor
public class RedissonDuplicationCheckStore implements DuplicationCheckStore {

    private final RedissonClient redissonClient;

    @Override
    public boolean tryOccupy(String key, long intervalSeconds) {
        return Boolean.TRUE.equals(redissonClient.getBucket(key).setIfAbsent("1", Duration.ofSeconds(intervalSeconds)));
    }
}
