package com.newzkl.platform.base.biz.order.model.dto.cci;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * CCI 活动下单校验查询 (biz-order 出站 port 入参)
 *
 * @author noah
 */
@Data
public class CciActivityCheckQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 活动ID
     */
    @NotNull
    private Long activityId;

    /**
     * 订单商品铺货 goods_id 集
     * @ext store_goods.goods_id (铺货表SPU ID), 与活动商品落库 goodsId 同源; 由铺货行主键换码而来
     */
    private List<Long> goodsIdList;
}
