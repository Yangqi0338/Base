package com.newzkl.platform.base.biz.ai.model.pricing;

import lombok.Data;

/**
 * AI 媒体价格查询条件
 *
 * @author KC
 */
@Data
public class AiMediaPriceQuery {

    /**
     * 价格档位编码
     * @ext 取 {@code AiEnum.MediaPriceCode#name()}
     */
    private String priceCode;
}
