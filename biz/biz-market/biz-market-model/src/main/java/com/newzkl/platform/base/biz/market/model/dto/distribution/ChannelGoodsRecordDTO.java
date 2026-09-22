package com.newzkl.platform.base.biz.market.model.dto.distribution;

import lombok.Data;

/**
 * 铺货记录级明细（供下游按商品展开在售来源）
 *
 * @author KC
 */
@Data
public class ChannelGoodsRecordDTO {

    /** 铺货记录ID
     */
    private Long storeGoodsId;

    /** 商品ID
     */
    private Long spuId;

    /** 渠道商账号ID
     */
    private Long channelId;

    /** 门店ID
     */
    private Long storeId;

    /** 渠道商售价
     * @ext 单位分, 取自铺货表 sell_price
     */
    private Long sellPriceCent;
}