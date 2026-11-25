package com.newzkl.platform.base.biz.ai.model.image;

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
 * 生图批量生成请求基类
 *
 * <p>四个生图场景各自继承本类并绑定场景请求模型, 单批任务上限与批内幂等键唯一性在本类统一校验</p>
 *
 * @param <T> 场景单次生成请求类型
 */
@Data
public abstract class AiImageBatchGenerateReq<T> {

    /**
     * 单批任务上限
     */
    public static final int MAX_TASKS = 4;

    /**
     * 生图任务列表
     * @ext 非空, 最多 4 个; 批内任务幂等键不允许重复
     */
    @NotEmpty
    @Size(max = MAX_TASKS)
    @Valid
    private List<@NotNull T> tasks;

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
        for (T task : tasks) {
            String key = task == null ? null : idempotentKeyOf(task);
            if (key != null && !keys.add(key)) {
                return false;
            }
        }
        return true;
    }

    /**
     * 取场景任务的幂等键
     *
     * @param task 场景单次生成请求
     * @return 幂等键
     */
    protected abstract String idempotentKeyOf(T task);
}
