package com.newzkl.platform.base.biz.ai.model.image;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AI 做图钱包概览
 *
 * <p>余额 + 各场景单张售价; 场景图、白底图、商品主图套图、商品详情页套图各一档</p>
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
     * 商品主图套图单张售价
     */
    private Money mainImageSetUnitPrice;

    /**
     * 商品详情页套图单张售价
     */
    private Money detailPageSetUnitPrice;
}