package com.newzkl.platform.base.biz.course.action.task;

import com.newzkl.platform.base.biz.course.domain.service.LearningContentDomain;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * 学习内容热度指数每日自增任务
 *
 * <p>每日执行一次, 按发布日分段随机加分: 第 1~7 天加 50~200, 第 8~30 天加 10~100, 满 30 天停止</p>
 *
 * @author noah
 */
@Component
@RequiredArgsConstructor
public class LearningHeatDailyIncrementTask {
    private final LearningContentDomain learningContentDomain;

    @XxlJob("learningHeatDailyIncrement")
    @DistributedLock(key = "'learningHeatDailyIncrement'", waitTime = 0, leaseTime = 600)
    public void dailyIncrement() {
        LocalDate statDate = LocalDate.now();
        learningContentDomain.dailyIncrementHeat(statDate);
    }
}
