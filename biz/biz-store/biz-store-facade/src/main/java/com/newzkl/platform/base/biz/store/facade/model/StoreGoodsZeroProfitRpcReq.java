package com.newzkl.platform.base.biz.store.facade.model;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;
import java.util.Map;

/**
 * 零利润铺货请求
 *
 * @author KC
 */
@Data
public class StoreGoodsZeroProfitRpcReq implements Serializable {

    /**
     * 渠道商账号 ID（同时作为店铺 ID）
     */
    private Long channelId;

    /**
     * SPU 主键
     */
    private Long spuId;

    /**
     * 授权商品采购价，未按规格定价时作为统一采购价
     */
    private Money purchasePrice;

    /**
     * 按原始 SKU ID 指定的采购价，传入时须覆盖全部待铺规格
     */
    private Map<Long, Money> skuPurchasePrices;
}
