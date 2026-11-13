package com.newzkl.platform.base.biz.finance.action.task;

import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 钱包限时余额过期清理 job
 *
 * <p>扫描所有钱包账户, 检查 {@code expireTime} 已到期的限时余额记录,
 * 从 {@code ext.expireTimes} 列表中移除过期项, 同步扣减 {@code termAmount} 与 {@code amount},
 * 不影响 {@code totalAmount} (累计入账总额不回退)。</p>
 *
 * <p>过期判定: {@code expireTime <= LocalDateTime.now()}, 包含等于时刻。</p>
 *
 * @author KC
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PurseTermAmountExpireJobHandler {

    /**
     * job 成功返回码
     */
    private static final String SUCCESS = "SUCCESS";

    private final AccountPurseDomain accountPurseDomain;

    /**
     * 清理所有钱包账户中已过期的限时余额
     *
     * @param param job 参数 (暂未使用)
     * @return 执行结果
     */
    @XxlJob("purseTermAmountExpire")
    public ReturnT<String> purseTermAmountExpire(String param) {
        int cleaned = accountPurseDomain.cleanExpiredTermAmount();
        log.info("钱包限时余额过期清理完成, 本轮处理 {} 个账户", cleaned);
        return new ReturnT<>(SUCCESS);
    }
}
