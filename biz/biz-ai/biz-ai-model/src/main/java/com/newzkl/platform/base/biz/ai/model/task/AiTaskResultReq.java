package com.newzkl.platform.base.biz.ai.model.task;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
/**
 * AI生成任务结果请求
 */
@Data
public class AiTaskResultReq {
    /**
     * 平台任务号
     */
    @NotBlank
    @Size(max = 64)
    private String taskNo;
}
