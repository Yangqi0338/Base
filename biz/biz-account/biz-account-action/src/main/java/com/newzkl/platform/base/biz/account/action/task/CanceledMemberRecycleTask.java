package com.newzkl.platform.base.biz.account.action.task;

import com.newzkl.platform.base.biz.account.domain.service.UserClientDomain;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 已注销用户回收任务
 *
 * @author KC
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CanceledMemberRecycleTask {

    private final UserClientDomain userClientDomain;

    @XxlJob("canceledMemberRecycle")
    @DistributedLock(key = "'canceledMemberRecycle'")
    public void recycle() {
        log.info("已注销用户回收任务开始执行");
        int deleted = userClientDomain.recycleCanceledMember();
        log.info("已注销用户回收任务执行完成, 删除行数: {}", deleted);
    }
}
