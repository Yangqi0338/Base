package com.newzkl.platform.base.biz.market.domain.market.support;

import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.redis.RedisEnum;
import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import com.newzkl.platform.base.common.ddd.model.constant.RedemptionCodeErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * 兑换码核销失败冻结
 *
 * <p>按账号累计「兑换码不存在」次数, 达到阈值后冻结固定时长; 计数存 Redis, 到期自动解除</p>
 */
@Slf4j
@Component
public class RedemptionCodeRedeemLimiter {

    /**
     * 触发冻结的失败次数
     */
    private static final long MAX_FAIL_COUNT = 6;

    /**
     * 失败计数窗口与冻结时长(分钟)
     */
    private static final long FREEZE_MINUTES = 15;

    /**
     * 校验账号核销未被冻结
     *
     * @param accountId 账号ID
     */
    public void checkNotFrozen(Long accountId) {
        long failCount = RedisUtil.numGet(failKey(accountId));
        ThrowsException.isTrue(failCount >= MAX_FAIL_COUNT,
                RedemptionCodeErrorCode.FREQUENT_OPERATION);
    }

    /**
     * 记录一次「兑换码不存在」, 达到阈值时冻结并抛出提示
     *
     * @param accountId 账号ID
     */
    public void recordFailure(Long accountId) {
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

    /**
     * 核销成功后清零失败计数
     *
     * @param accountId 账号ID
     */
    public void clear(Long accountId) {
        RedisUtil.del(failKey(accountId));
    }

    /**
     * 失败计数 key
     *
     * @param accountId 账号ID
     * @return Redis key
     */
    private String failKey(Long accountId) {
        return RedisEnum.Key.REDEMPTION_CODE_REDEEM_FAIL.getCode(accountId);
    }
}
