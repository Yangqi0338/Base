package com.newzkl.platform.base.biz.market.facade.model;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * CCI 分销下单校验入参
 *
 * <p>biz-order 下单时校验活动可用性与商品归属, 按活动维度整单挂一个活动</p>
 *
 * @author noah
 */
@Data
public class CciOrderCheckRpcQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 活动ID
     */
    private Long activityId;

    /**
     * 订单商品铺货 goods_id 集
     * @ext store_goods.goods_id (铺货表SPU ID), 与活动商品落库 goodsId 同源, 用于判定订单商品是否都在活动有效商品集内
     */
    private List<Long> goodsIds;
}
