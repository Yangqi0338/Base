package com.newzkl.platform.base.biz.ai.domain.agent.support;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 检索类 Agent 的单轮判定结果（LLM JSON 输出解析产物）
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TurnResult {

    /**
     * ASK 追问 / SUMMARIZE 待确认 / 检索动作（由各 Agent 约定动作名）
     */
    private String action;

    /**
     * 累积后的完整需求槽位
     */
    private DemandSlots slots;

    /**
     * 缺失的必要信息名
     */
    private List<String> missing;

    /**
     * 面向用户的回复文本
     */
    private String reply;
}
