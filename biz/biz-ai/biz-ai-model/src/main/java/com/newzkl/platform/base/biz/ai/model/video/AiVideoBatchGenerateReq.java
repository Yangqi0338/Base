package com.newzkl.platform.base.biz.ai.model.video;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 视频批量生成请求
 *
 * <p>任务列表内每个元素对应一个独立视频任务, 可分别配置模型、首帧广告图、提示词与生成参数</p>
 */
@Data
public class AiVideoBatchGenerateReq {

    /**
     * 单批任务上限
     */
    public static final int MAX_TASKS = 4;

    /**
     * 视频生成任务列表
     * @ext 非空, 最多 4 个; 批内任务幂等键不允许重复
     */
    @NotEmpty
    @Size(max = MAX_TASKS)
    @Valid
    private List<@NotNull AiVideoGenerateReq> tasks;

    /**
     * 校验批内任务幂等键不重复
     *
     * @return 无重复返回 true
     */
    @AssertTrue(message = "同一批次内任务幂等键不能重复")
    public boolean isIdempotentKeyUnique() {
        if (tasks == null) {
            return true;
        }
        Set<String> keys = new HashSet<>();
        for (AiVideoGenerateReq task : tasks) {
            if (task != null && task.getIdempotentKey() != null && !keys.add(task.getIdempotentKey())) {
                return false;
            }
        }
        return true;
    }
}
