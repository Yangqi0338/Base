package com.newzkl.platform.base.biz.store.facade.model;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;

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
     * 授权商品统一使用正数平台采购价，自有商品传 null，按商品及各 SKU 的渠道销售价采购。
     */
    private Money purchasePrice;
}
