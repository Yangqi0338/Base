package com.newzkl.platform.base.biz.ai.model.image;

import com.newzkl.platform.base.common.core.model.money.Money;

/**
 * 生图任务定价快照(按张合计)
 *
 * @param revenue   营收(向供应商收取)
 * @param modelCost 模型成本(付给供应商)
 */
public record AiImagePrice(
        Money revenue,
        Money modelCost) {

    /**
     * 按张数倍乘
     *
     * @param count 张数
     * @return 倍乘后的定价
     */
    public AiImagePrice times(long count) {
        return new AiImagePrice(revenue.multiply(count), modelCost.multiply(count));
    }

    /**
     * 合计两笔定价
     *
     * @param other 另一笔
     * @return 合计定价
     */
    public AiImagePrice plus(AiImagePrice other) {
        return new AiImagePrice(revenue.add(other.revenue()), modelCost.add(other.modelCost()));
    }

    /**
     * 营收是否为正
     *
     * @return 营收大于 0 返回 true
     */
    public boolean positive() {
        return revenue != null && revenue.greaterThanZero();
    }
}
