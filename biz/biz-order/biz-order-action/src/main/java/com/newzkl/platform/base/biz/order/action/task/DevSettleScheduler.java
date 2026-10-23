package com.newzkl.platform.base.biz.order.action.task;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * 测试环境结算快进: 每分钟触发结算 job, 仅 dev 生效。
 *
 * <p>生产仍由 XXL {@code settle} 每日执行; 此处不替代 XXL, 只用于测试环境加快验证。</p>
 */
@Configuration
@Profile("dev")
@EnableScheduling
@RequiredArgsConstructor
public class DevSettleScheduler {

    private final SettleTaskJobHandler settleTaskJobHandler;

    /**
     * 每分钟执行一次结算 (settleSettleRecord 已幂等, 无待结算订单不再打款)
     */
    @Scheduled(cron = "0 * * * * ?")
    public void settleEveryMinute() {
        settleTaskJobHandler.settle("");
    }
}
