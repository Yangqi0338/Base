package com.newzkl.platform.base.biz.ai.model.image;

import com.newzkl.platform.base.common.core.model.money.Money;

/**
 * 生图单张定价
 *
 * @param revenue   单张营收
 * @param modelCost 单张模型成本
 */
public record AiImageUnitPrice(
        Money revenue,
        Money modelCost) {

    /**
     * 该档定价
     *
     * @return 单张定价快照
     */
    public AiImagePrice price() {
        return new AiImagePrice(revenue, modelCost);
    }
}
