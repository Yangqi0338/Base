package com.newzkl.platform.base.biz.account.action.task;

import com.newzkl.platform.base.biz.account.domain.service.AccountEntitlementDomain;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 账号权益过期状态刷新任务
 *
 * <p>只做数据整洁, 门禁与查询始终以 endTime 判断生效</p>
 *
 * @author KC
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AccountEntitlementExpireTask {

    private final AccountEntitlementDomain entitlementDomain;

    /**
     * 把已过期的生效权益刷为已过期
     */
    @XxlJob("accountEntitlementExpire")
    @DistributedLock(key = "'accountEntitlementExpire'")
    public void expire() {
        int updated = entitlementDomain.expire();
        log.info("账号权益过期任务执行完成, 更新行数: {}", updated);
    }
}
