package com.newzkl.platform.base.biz.ai.domain.agent.support;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 检索类 Agent 的需求槽位（选品与导购共用的对话需求模型）
 *
 * <p>无状态设计：每轮由 LLM 从完整对话历史重放推断，不落存储</p>
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DemandSlots {

    /**
     * 商品品类
     */
    private String category;

    /**
     * 价格下限
     * @ext 单位元
     */
    private Long priceMin;

    /**
     * 价格上限
     * @ext 单位元
     */
    private Long priceMax;

    /**
     * 目标人群
     */
    private String audience;

    /**
     * 使用场景
     */
    private String scenario;

    /**
     * 风格偏好
     */
    private String style;
}
