package com.newzkl.platform.base.biz.ai.model.pricing;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Getter;

/**
 * AI 图片与视频价格档位
 */
@Getter
public enum AiMediaPriceCode {
    DETAIL_BALANCED("0.40", "0.60"),
    DETAIL_PRO("1.60", "2.00"),
    SCENE("0.30", "0.60"),
    WHITE_BG("0.30", "0.60"),
    VIDEO_720P("1.30", "2.00"),
    VIDEO_1080P("1.50", "2.00");

    /**
     * 初始模型成本
     */
    private final Money initialModelCost;

    /**
     * 初始平台售价
     */
    private final Money initialUnitPrice;

    AiMediaPriceCode(String modelCost, String unitPrice) {
        this.initialModelCost = Money.of(modelCost);
        this.initialUnitPrice = Money.of(unitPrice);
    }
}
