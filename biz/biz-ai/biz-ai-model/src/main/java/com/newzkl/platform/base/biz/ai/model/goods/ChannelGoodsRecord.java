package com.newzkl.platform.base.biz.ai.model.goods;

/**
 * 渠道商在售铺货记录（跨域取数映射后的本域结果，代表 C 端可售的一份商品）
 *
 * @param storeGoodsId  铺货记录 ID
 * @param spuId         商品 ID
 * @param channelId     渠道商账号 ID
 * @param storeId       门店 ID
 * @param sellPriceCent 该记录的渠道商售价（分），未设置时为 null
 * @author KC
 */
public record ChannelGoodsRecord(Long storeGoodsId, Long spuId, Long channelId,
                                 Long storeId, Long sellPriceCent) {
}