package com.newzkl.platform.base.biz.order.facade.model.order;

import com.newzkl.platform.base.common.ddd.facade.SkuOrderMessageVO;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 订单整单聚合 RPC 出参
 *
 * <p>facade 自带模型, 不暴露订单域内部 model; 一次查询承载订单级归属与商品行,
 * 由调用方按需取用, 避免为每个业务字段新增窄接口</p>
 *
 * @author KC
 */
@Data
public class OrderAggRpcRes implements Serializable {

    /**
     * 订单主键
     */
    private Long orderId;

    /**
     * 订单归属门店ID(一单一店)
     */
    private Long storeId;

    /**
     * 订单商品行
     */
    private List<SkuOrderMessageVO> skuOrderList;
}
