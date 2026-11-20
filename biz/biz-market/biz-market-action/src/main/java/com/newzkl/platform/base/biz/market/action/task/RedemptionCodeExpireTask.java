package com.newzkl.platform.base.biz.market.action.task;

import com.newzkl.platform.base.biz.market.domain.market.RedemptionCodeDomain;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 兑换码批次到期任务
 *
 * <p>把截止时间已过的活动批次置为已结束, 未使用券码置为已过期; 已使用券码与权益不受影响</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RedemptionCodeExpireTask {

    private final RedemptionCodeDomain redemptionCodeDomain;

    /**
     * 处理已到期批次
     */
    @XxlJob("redemptionCodeExpire")
    @DistributedLock(key = "'redemptionCodeExpire'")
    public void expire() {
        int count = redemptionCodeDomain.expire();
        log.info("兑换码批次到期任务执行完成, 处理批次数: {}", count);
    }
}
