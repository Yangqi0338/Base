package com.newzkl.platform.base.biz.content.infrastructure.adapt.repository;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.ChanmamaCacheRepository;
import com.newzkl.platform.base.biz.content.model.res.ChanmamaCalendarRes;
import com.newzkl.platform.base.biz.content.model.res.ChanmamaDayDetailRes;
import com.newzkl.platform.base.biz.content.model.res.ChanmamaDayTrendRes;
import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 蝉妈妈数据 Redis 缓存实现
 *
 * <p>统一存上游 JSON 字符串, 避免 Redisson 对象编解码差异</p>
 *
 * @author KC
 */
@Slf4j
@Repository
public class ChanmamaCacheRepositoryImpl implements ChanmamaCacheRepository {

    @Override
    public List<ChanmamaCalendarRes> getCalendar(String key) {
        String json = RedisUtil.get(key);
        if (StrUtil.isBlank(json)) {
            return null;
        }
        try {
            return JSONUtil.toList(json, ChanmamaCalendarRes.class);
        } catch (Exception e) {
            removeDirtyKey(key);
            return null;
        }
    }

    @Override
    public void putCalendar(String key, List<ChanmamaCalendarRes> data, long ttlSeconds) {
        RedisUtil.set(key, JSONUtil.toJsonStr(data), ttlSeconds);
    }

    @Override
    public ChanmamaDayDetailRes getDayDetail(String key) {
        String json = RedisUtil.get(key);
        if (StrUtil.isBlank(json)) {
            return null;
        }
        try {
            return JSONUtil.toBean(json, ChanmamaDayDetailRes.class);
        } catch (Exception e) {
            removeDirtyKey(key);
            return null;
        }
    }

    @Override
    public void putDayDetail(String key, ChanmamaDayDetailRes data, long ttlSeconds) {
        RedisUtil.set(key, JSONUtil.toJsonStr(data), ttlSeconds);
    }

    @Override
    public ChanmamaDayTrendRes getDayTrend(String key) {
        String json = RedisUtil.get(key);
        if (StrUtil.isBlank(json)) {
            return null;
        }
        try {
            return JSONUtil.toBean(json, ChanmamaDayTrendRes.class);
        } catch (Exception e) {
            removeDirtyKey(key);
            return null;
        }
    }

    @Override
    public void putDayTrend(String key, ChanmamaDayTrendRes data, long ttlSeconds) {
        RedisUtil.set(key, JSONUtil.toJsonStr(data), ttlSeconds);
    }

    /**
     * 清理无法反序列化的脏键
     *
     * @param key 缓存键
     */
    private void removeDirtyKey(String key) {
        log.warn("蝉妈妈缓存解析失败, 清理脏键: {}", key);
        RedisUtil.del(key);
    }
}
