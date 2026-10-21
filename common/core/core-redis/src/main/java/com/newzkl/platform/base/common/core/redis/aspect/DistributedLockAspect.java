package com.newzkl.platform.base.common.core.redis.aspect;


import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.utils.spring.SpElParseUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * 分布式锁切面
 *
 * <p>显式置于高优先级: 锁必须在事务切面之外获取/释放, 保证"释放锁"发生在"事务提交"之后。
 * 否则并发请求会在前一笔事务提交前拿到锁, 先查后写的判重失效(典型场景: 同手机号并发注册双写)。</p>
 *
 * <p>不可用 {@code HIGHEST_PRECEDENCE}: 必须排在 ExposeInvocationInterceptor(HIGHEST_PRECEDENCE + 1)之后,
 * 否则 {@code @annotation(distributedLock)} 参数绑定拿不到当前 invocation,
 * 运行时抛 "JoinPointMatch was NOT bound in invocation"。</p>
 */
@Aspect
@Component
@Slf4j
@RequiredArgsConstructor
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class DistributedLockAspect {

    private final String prefix = "DistributedLock:";
    private final RedissonClient redissonClient;

    @Around("@annotation(distributedLock)")
    public Object around(ProceedingJoinPoint joinPoint, DistributedLock distributedLock) throws Throwable {
        String key = distributedLock.key();
        String lockKey = SpElParseUtil.generateKeyBySpEL(key, joinPoint);
        if (StrUtil.isEmpty(lockKey)) {
            key = joinPoint.getSignature().getName();
        } else {
            key = lockKey;
        }
        String rKey = prefix + key;
        log.info("加锁:{}", rKey);
        RLock lock = redissonClient.getLock(rKey);
        try {
            if (lock.tryLock(distributedLock.waitTime(), distributedLock.leaseTime(), TimeUnit.SECONDS)) {
                return joinPoint.proceed();
            } else {
                log.info("加锁失败:{}", rKey);
                throw new PlatformException(BaseErrorCode.SERVER, distributedLock.errorMsg());
            }
        } finally {
            if (lock.isLocked() && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
            log.info("释放锁:{}", rKey);
        }
    }
}
