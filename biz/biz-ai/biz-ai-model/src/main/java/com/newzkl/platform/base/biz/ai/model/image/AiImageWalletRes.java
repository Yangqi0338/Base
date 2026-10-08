package com.newzkl.platform.base.biz.ai.model.image;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AI 做图钱包概览
 *
 * <p>余额 + 各场景单张售价; 场景图与白底图单档, 商详套图分均衡/专业两档</p>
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
     * 白底图单张售价
     */
    private Money whiteBackgroundUnitPrice;

    /**
     * 商详套图均衡档单张售价
     */
    private Money suitBalancedUnitPrice;

    /**
     * 商详套图专业档单张售价
     */
    private Money suitProUnitPrice;
}