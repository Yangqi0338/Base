package com.newzkl.platform.base.biz.ai.model.pricing;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 平台保存 AI 媒体价格请求
 *
 * <p>按价格档位编码逐条 upsert, 库中未配置档位新增, 已配置档位覆盖</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiMediaPriceSaveReq {

    /**
     * 价格配置列表
     * @ext 至少一个, 每项按价格档位编码定位
     */
    @NotEmpty
    @Valid
    private List<AiMediaPriceDTO> prices;
}