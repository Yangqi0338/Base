package com.newzkl.platform.base.biz.market.facade.model;

import lombok.Data;

/**
 * 铺货记录级明细（对外契约，代表 C 端可售的一份商品）
 *
 * @author KC
 */
@Data
public class ChannelGoodsRecordVO {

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
     * @ext 单位分, 取自铺货表 sell_price, 未设置时为空
     */
    private Long sellPriceCent;
}