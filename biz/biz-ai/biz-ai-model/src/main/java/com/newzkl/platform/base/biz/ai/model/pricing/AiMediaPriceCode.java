package com.newzkl.platform.base.biz.ai.model.pricing;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Getter;

/**
 * AI 图片与视频价格档位
 *
 * <p>场景图与白底图为单档固定价, 仅商详套图分均衡/专业两档</p>
 */
@Getter
public enum AiMediaPriceCode {

    /** 场景图 */
    SCENE("0.30", "0.60"),
    /** 白底图（商品换背景） */
    WHITE_BG("0.30", "0.60"),
    /** 商详套图: 均衡档 */
    SUIT_BALANCED("0.40", "0.60"),
    /** 商详套图: 专业档 */
    SUIT_PRO("1.60", "2.00"),
    /** 图生视频: 720P */
    VIDEO_720P("1.30", "2.00"),
    /** 图生视频: 1080P */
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