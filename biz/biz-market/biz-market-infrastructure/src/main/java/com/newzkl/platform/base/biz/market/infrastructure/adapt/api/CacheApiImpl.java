package com.newzkl.platform.base.biz.market.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.market.domain.adapt.api.CacheApi;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.redis.RedisEnum;
import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import com.newzkl.platform.base.common.ddd.model.constant.RedemptionCodeErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * 兑换码核销失败冻结的 Redis 实现
 */
@Slf4j
@Component("marketCacheApi")
public class CacheApiImpl implements CacheApi {

    private static final long MAX_FAIL_COUNT = 6;

    private static final long FREEZE_MINUTES = 15;

    @Override
    public void checkRedemptionCodeNotFrozen(Long accountId) {
        long failCount = RedisUtil.numGet(failKey(accountId));
        ThrowsException.isTrue(failCount >= MAX_FAIL_COUNT, RedemptionCodeErrorCode.FREQUENT_OPERATION);
    }

    @Override
    public void recordRedemptionCodeFailure(Long accountId) {
        String key = failKey(accountId);
        long failCount = RedisUtil.incrBy(key);
        if (failCount == 1) {
            RedisUtil.expire(key, FREEZE_MINUTES, TimeUnit.MINUTES);
        }
        if (failCount >= MAX_FAIL_COUNT) {
            RedisUtil.expire(key, FREEZE_MINUTES, TimeUnit.MINUTES);
            log.warn("[market][redemption] 核销连续失败冻结 accountId={} failCount={}", accountId, failCount);
            ThrowsException.exception(RedemptionCodeErrorCode.FREQUENT_OPERATION);
        }
    }

    @Override
    public void redemptionCodeClear(Long accountId) {
        RedisUtil.del(failKey(accountId));
    }

    private String failKey(Long accountId) {
        return RedisEnum.Key.REDEMPTION_CODE_REDEEM_FAIL.getCode(accountId);
    }
}
