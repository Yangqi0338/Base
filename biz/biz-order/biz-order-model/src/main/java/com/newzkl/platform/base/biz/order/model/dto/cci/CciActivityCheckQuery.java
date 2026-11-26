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
     * 订单商品铺货行 ID 集
     * @ext store_goods 主键, 即订单商品 storeGoodsId
     */
    private List<Long> storeGoodsIdList;
}
