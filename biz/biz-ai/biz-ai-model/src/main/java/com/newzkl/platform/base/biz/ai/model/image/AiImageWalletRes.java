package com.newzkl.platform.base.biz.ai.model.image;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AI 做图钱包概览
 *
 * <p>算力余额 + 各场景单张算力售价; 场景图、白底图、商品主图套图、商品详情页套图、图片设计各一档</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiImageWalletRes {

    /**
     * 算力余额
     */
    private Long balance;

    /**
     * 场景图单张售价(算力)
     */
    private Long sceneUnitPrice;

    /**
     * 白底图单张售价(算力)
     */
    private Long whiteBackgroundUnitPrice;

    /**
     * 商品主图套图单张售价(算力)
     */
    private Long mainImageSetUnitPrice;

    /**
     * 商品详情页套图单张售价(算力)
     */
    private Long detailPageSetUnitPrice;

    /**
     * 图片设计单张售价(算力)
     */
    private Long imageDesignUnitPrice;
}
