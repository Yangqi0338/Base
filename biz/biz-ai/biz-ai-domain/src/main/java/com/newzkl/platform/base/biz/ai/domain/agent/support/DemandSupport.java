package com.newzkl.platform.base.biz.ai.domain.agent.support;

/**
 * 需求槽位到检索文本与中文需求描述的映射支撑
 *
 * @author KC
 */
public final class DemandSupport {

    private DemandSupport() {
    }

    /**
     * 槽位 → 向量检索文本（品类 + 人群 + 场景 + 风格拼接，价格走硬过滤不进文本）
     *
     * @param slots 需求槽位
     * @return 检索文本（全空时返回空串）
     */
    public static String retrievalText(DemandSlots slots) {
        StringBuilder sb = new StringBuilder();
        if (slots.getCategory() != null) {
            sb.append(slots.getCategory()).append(" ");
        }
        if (slots.getAudience() != null) {
            sb.append(slots.getAudience()).append(" ");
        }
        if (slots.getScenario() != null) {
            sb.append(slots.getScenario()).append(" ");
        }
        if (slots.getStyle() != null) {
            sb.append(slots.getStyle());
        }
        return sb.toString().trim();
    }

    /**
     * 槽位 → 中文需求描述（注入第二轮提示词）
     *
     * @param slots      需求槽位
     * @param priceLabel 价格文案（各 Agent 用词不同，如价位 / 预算）
     * @return 中文需求描述（全空时返回空串）
     */
    public static String describe(DemandSlots slots, String priceLabel) {
        StringBuilder sb = new StringBuilder();
        if (slots.getCategory() != null) {
            sb.append("品类 ").append(slots.getCategory());
        }
        if (slots.getPriceMin() != null || slots.getPriceMax() != null) {
            sb.append("，").append(priceLabel).append(" ");
            if (slots.getPriceMin() != null && slots.getPriceMax() != null) {
                sb.append(slots.getPriceMin()).append("-").append(slots.getPriceMax()).append("元");
            } else if (slots.getPriceMin() != null) {
                sb.append(slots.getPriceMin()).append("元以上");
            } else {
                sb.append(slots.getPriceMax()).append("元以内");
            }
        }
        if (slots.getAudience() != null) {
            sb.append("，人群 ").append(slots.getAudience());
        }
        if (slots.getScenario() != null) {
            sb.append("，场景 ").append(slots.getScenario());
        }
        if (slots.getStyle() != null) {
            sb.append("，风格 ").append(slots.getStyle());
        }
        return sb.toString();
    }
}