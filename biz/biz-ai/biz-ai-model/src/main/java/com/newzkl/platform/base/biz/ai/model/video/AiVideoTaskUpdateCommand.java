package com.newzkl.platform.base.biz.ai.model.video;
import lombok.Data;
import com.newzkl.platform.base.biz.ai.model.task.*;

/**
 * 视频任务条件更新
 */
@Data
public class AiVideoTaskUpdateCommand {
    /**
     * 更新后的任务快照
     */
    private AiTaskDTO task;
    /**
     * 预期状态
     */
    private AiTaskStatus expectedStatus;
    /**
     * 预期并发版本
     */
    private Long expectedVersion;
}
