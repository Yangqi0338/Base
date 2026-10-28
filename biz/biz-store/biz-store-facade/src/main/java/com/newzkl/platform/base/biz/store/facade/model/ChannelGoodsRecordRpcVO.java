package com.newzkl.platform.base.biz.store.facade.model;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;

/**
 * 铺货记录级明细（对外契约，代表 C 端可售的一份商品）
 *
 * @author KC
 */
@Data
public class ChannelGoodsRecordRpcVO extends BaseRes {

    /**
     * 商品ID
     */
    private Long spuId;

    /**
     * 商品编码 (spu.code)
     */
    private String spuCode;

    /**
     * 渠道商账号ID
     */
    private Long channelId;

    /**
     * 门店ID
     */
    private Long storeId;

    /**
     * 渠道商售价
     */
    private Money sellPrice;
}