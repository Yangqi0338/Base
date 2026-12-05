package com.newzkl.platform.base.biz.content.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.content.domain.adapt.api.CacheApi;
import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * 素材商品访问缓存实现
 */
@Component("contentCacheApi")
public class CacheApiImpl implements CacheApi {

    private static final int SPU_ACCESS_MAX_SIZE = 200;

    private static final int SPU_ACCESS_EXPIRE_DAYS = 7;

    @Override
    public List<Long> listRecentSpuIds(Long accountId, MaterialEnum.MediaType mediaType, Long folderId, int limit) {
        String cacheKey = spuAccessKey(accountId, mediaType, folderId);
        List<Object> cached = RedisUtil.lRange(cacheKey, 0, SPU_ACCESS_MAX_SIZE - 1L);
        if (CollUtil.isEmpty(cached)) {
            return List.of();
        }
        return cached.stream().map(value -> Long.parseLong(value.toString())).distinct().limit(limit).toList();
    }

    @Override
    public void recordSpuAccess(Long accountId, MaterialEnum.MediaType mediaType, Long folderId, List<Long> spuIds) {
        try {
            String key = spuAccessKey(accountId, mediaType, folderId);
            Object[] values = spuIds.stream().filter(Objects::nonNull).map(Object::toString).toArray();
            if (values.length == 0) {
                return;
            }
            RedisUtil.lPush(key, values);
            RedisUtil.lTrim(key, 0, SPU_ACCESS_MAX_SIZE - 1);
            RedisUtil.expire(key, SPU_ACCESS_EXPIRE_DAYS, TimeUnit.DAYS);
        } catch (Exception ignored) {
            // 缓存写入失败不影响分页主流程
        }
    }

    private static String spuAccessKey(Long accountId, MaterialEnum.MediaType mediaType, Long folderId) {
        String media = mediaType == null ? "ALL" : mediaType.name();
        String folder = folderId == null ? "ALL" : folderId.toString();
        return "material:spu:access:" + accountId + ":" + media + ":" + folder;
    }
}
