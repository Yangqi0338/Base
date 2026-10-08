package com.newzkl.platform.base.biz.ai.model.image;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AI 做图钱包概览
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiImageWalletRes {

    /**
     * 营销金余额
     */
    private Money balance;

    /**
     * 场景图单张售价
     */
    private Money sceneUnitPrice;

    /**
     * 套图非 A+ 图单张售价
     */
    private Money suitUnitPrice;

    /**
     * A+ 图单张售价
     */
    private Money aplusUnitPrice;

    /**
     * 白底图单张售价
     */
    private Money whiteBackgroundUnitPrice;
}
