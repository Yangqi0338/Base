package com.newzkl.platform.base.biz.ai.model.model;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 模型详情查询
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiModelDetailQuery {

    /**
     * 模型 ID
     */
    @NotNull
    private Long modelId;
}