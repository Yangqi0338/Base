package com.newzkl.platform.base.common.core.redis.aspect;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.aop.interceptor.ExposeInvocationInterceptor;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 分布式锁切面顺序测试
 *
 * <p>锁必须包在事务外层: 先提交事务再释放锁, 否则并发请求会读到未提交前的旧状态, "先查后写"判重失效。
 * 同时必须排在 {@link ExposeInvocationInterceptor} 之后, 否则 {@code @annotation(distributedLock)}
 * 参数绑定拿不到当前 invocation, 运行时抛 "JoinPointMatch was NOT bound in invocation"。
 *
 * @author KC
 */
@DisplayName("分布式锁切面顺序")
class DistributedLockAspectOrderTest {

    @Test
    @DisplayName("锁切面排在 ExposeInvocationInterceptor 之后、事务切面之前")
    void aspectShouldBeOrderedBetweenExposeInvocationAndTransaction() {
        Order order = DistributedLockAspect.class.getAnnotation(Order.class);

        assertNotNull(order, "锁切面必须显式声明 @Order, 否则与事务切面顺序不确定");
        assertTrue(order.value() > ExposeInvocationInterceptor.INSTANCE.getOrder(),
                "锁切面须排在 ExposeInvocationInterceptor 之后, 否则注解参数绑定失败");
        assertTrue(order.value() < Ordered.LOWEST_PRECEDENCE, "锁切面须排在事务切面(默认 LOWEST_PRECEDENCE)之前");
    }

    @Test
    @DisplayName("经 AOP 代理调用 @DistributedLock 方法可正常绑定注解并执行")
    void proxiedInvocationShouldBindAnnotation() throws Exception {
        RLock lock = mock(RLock.class);
        when(lock.tryLock(anyLong(), anyLong(), eq(TimeUnit.SECONDS))).thenReturn(true);
        RedissonClient redissonClient = mock(RedissonClient.class);
        when(redissonClient.getLock(anyString())).thenReturn(lock);

        AspectJProxyFactory factory = new AspectJProxyFactory(new LockedTarget());
        factory.setProxyTargetClass(true);
        factory.addAspect(new DistributedLockAspect(redissonClient));
        LockedTarget proxy = factory.getProxy();

        assertEquals("ok", proxy.run());
        verify(redissonClient).getLock("DistributedLock:run");
    }

    /**
     * 测试目标: 无 key 时按方法名加锁
     */
    static class LockedTarget {

        /**
         * 加锁方法
         *
         * @return 固定结果
         */
        @DistributedLock(waitTime = 0, leaseTime = 5)
        public String run() {
            return "ok";
        }
    }
}
