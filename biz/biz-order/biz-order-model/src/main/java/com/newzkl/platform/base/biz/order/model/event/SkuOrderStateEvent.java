package com.newzkl.platform.base.biz.order.model.event;

import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * SKU 订单状态变更业务事件
 *
 * <p>由 biz-order 在 SKU 行状态迁移成功后逐行发布（退款通过等场景），订阅方自行按
 * orderType 过滤。当前无消费者，属预留事件：负载自包含 SKU 行与交易单标识，
 * 订阅方零回查即可路由与归集</p>
 *
 * @author KC
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class SkuOrderStateEvent implements Serializable {

    /**
     * SKU 订单号
     */
    private String skuOrderNo;

    /**
     * 交易单号
     */
    private String orderNo;

    /**
     * 外部订单号（订阅方路由用）
     */
    private String outOrderNo;

    /**
     * 下单主体账户ID 乐态订单即渠道商
     */
    private Long channelId;

    /**
     * 归属供应商账户ID
     */
    private Long supplierId;

    /**
     * 订单类型
     */
    private OrderEnum.OrderType orderType;

    /**
     * 变更前状态
     */
    private OrderEnum.State sourceState;

    /**
     * 变更后状态
     */
    private OrderEnum.State newState;
}
