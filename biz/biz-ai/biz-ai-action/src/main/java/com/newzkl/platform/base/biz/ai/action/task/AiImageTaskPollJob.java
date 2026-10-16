package com.newzkl.platform.base.biz.ai.action.task;

import com.newzkl.platform.base.biz.ai.application.image.service.AiImageService;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 生图任务推进任务（服务端主动轮询）
 *
 * <p>图像生成是异步无回调的, 故由服务端定时回源收敛终态: 成功落图、失败/审核不通过返还营销金、
 * 超过阈值仍未出图判为超时并返还。单轮限量处理, 建议低频调度, 勿挂高频 cron</p>
 *
 * @author Reach
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AiImageTaskPollJob {

    /**
     * 单轮最多处理条数, 防止拖垮供应商接口与自身
     */
    private static final int BATCH_SIZE = 200;

    private final AiImageService aiImageService;

    /**
     * 推进未完成生图任务
     *
     * @param param 任务参数, 可空
     * @return 执行结果
     */
    @XxlJob("aiPollImageTask")
    public ReturnT<String> pollImageTask(String param) {
        int finished;
        try {
            finished = aiImageService.pollUnfinished(BATCH_SIZE);
        } catch (Exception e) {
            log.error("生图任务轮询异常", e);
            return new ReturnT<>(ReturnT.FAIL_CODE, "生图任务轮询异常: " + e.getMessage());
        }
        log.info("生图任务轮询结束 finished={}", finished);
        return new ReturnT<>("SUCCESS");
    }
}
