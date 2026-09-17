package com.newzkl.platform.base.biz.ai.facade.model;

import java.util.List;
import java.util.Map;

/**
 * AI 对话补全请求（facade 层，只用 JDK 类型）
 *
 * @param message   用户消息
 * @param identity  身份标识（SUPPLIER/CHANNEL/ADMIN 等）
 * @param accountId 账号 ID
 * @param agentType Agent 类型（BI_ASSISTANT/SELECTION/SHOPPING_GUIDE/LISTING/GENERAL_ASSISTANT）
 * @param context   可选上下文（如商品信息、订单信息，供 AI 参考）
 * @author KC
 */
public record AiCompletionReq(
        String message,
        String identity,
        Long accountId,
        String agentType,
        Map<String, Object> context
) {
}
