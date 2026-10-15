package com.newzkl.platform.base.biz.ai.model.goods;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 渠道商在售铺货记录（跨域取数映射后的本域结果，代表 C 端可售的一份商品）
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChannelGoodsRecord {

    /**
     * 铺货记录 ID
     */
    private Long storeGoodsId;

    /**
     * 商品 ID
     */
    private Long spuId;

    /**
     * 渠道商账号 ID
     */
    private Long channelId;

    /**
     * 门店 ID
     */
    private Long storeId;

    /**
     * 该记录的渠道商售价
     * @ext 单位分, 未设置时为 null
     */
    private Long sellPriceCent;
}
