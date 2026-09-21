package com.newzkl.platform.base.biz.ai.domain.agent.support;

/**
 * 检索类 Agent 的需求槽位（选品与导购共用的对话需求模型）
 *
 * <p>无状态设计：每轮由 LLM 从完整对话历史重放推断，不落存储</p>
 *
 * @param category  商品品类
 * @param priceMin  价格下限（元）
 * @param priceMax  价格上限（元）
 * @param audience  目标人群
 * @param scenario  使用场景
 * @param style     风格偏好
 * @author KC
 */
public record DemandSlots(
        String category,
        Long priceMin,
        Long priceMax,
        String audience,
        String scenario,
        String style
) {
}