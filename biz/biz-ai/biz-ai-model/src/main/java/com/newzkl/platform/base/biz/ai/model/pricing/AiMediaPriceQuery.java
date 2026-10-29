package com.newzkl.platform.base.biz.ai.model.pricing;

import lombok.Data;



import lombok.EqualsAndHashCode;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
/**
 * AI 媒体价格查询条件
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AiMediaPriceQuery extends QuerySupport {

    /**
     * 价格档位编码
     * @ext 取 {@code AiEnum.MediaPriceCode#name()}
     */
    private String priceCode;
}
