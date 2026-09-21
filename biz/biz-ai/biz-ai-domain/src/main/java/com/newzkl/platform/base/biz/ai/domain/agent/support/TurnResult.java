package com.newzkl.platform.base.biz.ai.domain.agent.support;

import java.util.List;

/**
 * 检索类 Agent 的单轮判定结果（LLM JSON 输出解析产物）
 *
 * @param action  ASK 追问 / SUMMARIZE 待确认 / 检索动作（由各 Agent 约定动作名）
 * @param slots   累积后的完整需求槽位
 * @param missing 缺失的必要信息名
 * @param reply   面向用户的回复文本
 * @author KC
 */
public record TurnResult(
        String action,
        DemandSlots slots,
        List<String> missing,
        String reply
) {
}