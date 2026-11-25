package com.newzkl.platform.base.biz.market.domain.market.support;

import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.redis.RedisEnum;
import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import com.newzkl.platform.base.common.ddd.model.constant.RedemptionCodeErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;

/**
 * 兑换码核销失败冻结测试
 */
@DisplayName("兑换码核销失败冻结")
class RedemptionCodeRedeemLimiterTest {

    private static final Long ACCOUNT_ID = 300L;

    private static final String FAIL_KEY = RedisEnum.Key.REDEMPTION_CODE_REDEEM_FAIL.getCode(ACCOUNT_ID);

    private final RedemptionCodeRedeemLimiter limiter = new RedemptionCodeRedeemLimiter();

    @Test
    @DisplayName("失败次数未达阈值时放行")
    void shouldPassWhenBelowThreshold() {
        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            redis.when(() -> RedisUtil.numGet(FAIL_KEY)).thenReturn(5L);

            limiter.checkNotFrozen(ACCOUNT_ID);

            redis.verify(() -> RedisUtil.numGet(FAIL_KEY));
        }
    }

    @Test
    @DisplayName("失败次数达到阈值时拒绝并提示稍后再试")
    void shouldRejectWhenFrozen() {
        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            redis.when(() -> RedisUtil.numGet(FAIL_KEY)).thenReturn(6L);

            BusinessException exception = assertThrows(BusinessException.class,
                    () -> limiter.checkNotFrozen(ACCOUNT_ID));

            assertTrue(exception.equalsCode(RedemptionCodeErrorCode.FREQUENT_OPERATION));
            assertEquals("请勿频繁操作,稍后再试", exception.getMessage());
        }
    }

    @Test
    @DisplayName("首次失败设置十五分钟过期")
    void shouldExpireOnFirstFailure() {
        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            redis.when(() -> RedisUtil.incrBy(FAIL_KEY)).thenReturn(1L);

            limiter.recordFailure(ACCOUNT_ID);

            redis.verify(() -> RedisUtil.expire(FAIL_KEY, 15L, TimeUnit.MINUTES));
        }
    }

    @Test
    @DisplayName("中间失败不重置过期时间")
    void shouldNotResetExpireBeforeThreshold() {
        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            redis.when(() -> RedisUtil.incrBy(FAIL_KEY)).thenReturn(5L);

            limiter.recordFailure(ACCOUNT_ID);

            redis.verify(() -> RedisUtil.expire(FAIL_KEY, 15L, TimeUnit.MINUTES), never());
        }
    }

    @Test
    @DisplayName("第六次失败冻结并重置过期时间")
    void shouldFreezeOnSixthFailure() {
        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            redis.when(() -> RedisUtil.incrBy(FAIL_KEY)).thenReturn(6L);

            BusinessException exception = assertThrows(BusinessException.class,
                    () -> limiter.recordFailure(ACCOUNT_ID));

            assertTrue(exception.equalsCode(RedemptionCodeErrorCode.FREQUENT_OPERATION));
            redis.verify(() -> RedisUtil.expire(FAIL_KEY, 15L, TimeUnit.MINUTES));
        }
    }

    @Test
    @DisplayName("核销成功清零失败计数")
    void shouldClearOnSuccess() {
        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            limiter.clear(ACCOUNT_ID);

            redis.verify(() -> RedisUtil.del(FAIL_KEY));
        }
    }
}
