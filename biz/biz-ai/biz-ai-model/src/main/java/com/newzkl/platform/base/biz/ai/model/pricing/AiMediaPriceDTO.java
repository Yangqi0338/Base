package com.newzkl.platform.base.biz.ai.model.pricing;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.money.MoneyDigits;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AI 媒体价格配置
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiMediaPriceDTO {

    /**
     * 价格档位
     */
    @NotNull
    private AiEnum.MediaPriceCode code;

    /**
     * 模型成本
     * @ext 单位元; 图片档位按张计价, 视频档位按个计价
     */
    @NotNull
    @MoneyDigits(min = 0)
    private Money modelCost;

    /**
     * 平台售价
     * @ext 单位元; 图片档位按张计价, 视频档位按个计价
     */
    @NotNull
    @MoneyDigits(min = 0)
    private Money unitPrice;
}
