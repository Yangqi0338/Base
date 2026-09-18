package com.newzkl.platform.base.biz.ai.model.opening;

import jakarta.validation.constraints.NotBlank;

/**
 * AI 开场白请求
 *
 * @param agentType Agent 类型前缀（bi/selection/shopping/listing/assistant，缺省 assistant）
 * @author KC
 */
public record AiOpeningReq(
        @NotBlank(message = "agentType 不能为空")
        String agentType
) {
}
