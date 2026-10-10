package com.newzkl.platform.base.biz.ai.action.task;

import com.newzkl.platform.base.biz.ai.application.video.service.AiVideoService;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 生成视频任务轮询
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AiVideoTaskPollJob {
    private static final int BATCH_SIZE = 20;
    private final AiVideoService service;

    /**
     * 推进生成视频任务
     *
     * @param param 调度参数
     * @return 执行结果
     */
    @XxlJob("aiPollVideoTask")
    public ReturnT<String> pollVideoTask(String param) {
        try {
            int count = service.pollUnfinished(BATCH_SIZE);
            log.info("视频任务轮询结束 finished={}", count);
            return new ReturnT<>("SUCCESS");
        } catch (Exception e) {
            log.error("视频任务轮询异常", e);
            return new ReturnT<>(ReturnT.FAIL_CODE, "视频任务轮询异常");
        }
    }
}
