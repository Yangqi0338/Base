package com.newzkl.platform.base.biz.ai.model.image;

import com.newzkl.platform.base.common.core.model.money.Money;

/**
 * AI 做图钱包概览
 *
 * @param balance         营销金余额
 * @param sceneUnitPrice  场景图单张售价
 * @param suitUnitPrice   套图非 A+ 图单张售价
 * @param aplusUnitPrice  A+ 图单张售价
 */
public record AiImageWalletRes(
        Money balance,
        Money sceneUnitPrice,
        Money suitUnitPrice,
        Money aplusUnitPrice) {
}
