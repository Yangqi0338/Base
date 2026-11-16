package com.newzkl.platform.base.biz.course.action.task;

import com.newzkl.platform.base.biz.course.domain.service.LearningContentDomain;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.base.common.ddd.model.duplicate.DuplicationCheckStore;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * 学习内容热度指数每日自增任务
 *
 * <p>每日执行一次, 按发布日分段随机加分: 第 1~7 天加 50~200, 第 8~30 天加 10~100, 满 30 天停止</p>
 *
 * @author noah
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LearningHeatDailyIncrementTask {

    /**
     * 同日重跑占位时长(秒), 覆盖当天全时段防重跑双倍加分
     */
    private static final long OCCUPY_SECONDS = 2 * 24 * 3600L;

    private final LearningContentDomain learningContentDomain;
    private final DuplicationCheckStore duplicationCheckStore;

    @XxlJob("learningHeatDailyIncrement")
    @DistributedLock(key = "'learningHeatDailyIncrement'", waitTime = 0, leaseTime = 600)
    public void dailyIncrement() {
        LocalDate statDate = LocalDate.now();
        // 同日已跑过则直接跳过, 只拦本任务自身(租户无关), 分布式锁拦并发
        if (!duplicationCheckStore.tryOccupy("job:learning:heat:incr:" + statDate, OCCUPY_SECONDS)) {
            log.info("热度指数每日自增当日已执行, 跳过: statDate={}", statDate);
            return;
        }
        learningContentDomain.dailyIncrementHeat(statDate);
    }
}
