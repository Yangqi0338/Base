package com.newzkl.platform.base.biz.ai.domain.adapt.repository;

import com.newzkl.platform.base.biz.ai.model.pricing.AiMediaPriceCode;
import com.newzkl.platform.base.biz.ai.model.pricing.AiMediaPriceDTO;

import java.util.List;

/**
 * AI 媒体价格持久化端口
 */
public interface AiMediaPriceRepository {

    /**
     * 查询全部价格档位
     *
     * @return 价格配置列表
     */
    List<AiMediaPriceDTO> list();

    /**
     * 查询指定价格档位
     *
     * @param code 档位编码
     * @return 价格配置，缺失时返回 null
     */
    AiMediaPriceDTO find(AiMediaPriceCode code);

    /**
     * 更新指定价格档位
     *
     * @param price 价格配置
     * @return 更新行数
     */
    int update(AiMediaPriceDTO price);

}
