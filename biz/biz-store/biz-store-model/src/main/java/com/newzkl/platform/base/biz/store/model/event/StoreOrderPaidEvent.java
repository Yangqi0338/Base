package com.newzkl.platform.base.biz.store.model.event;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 门店订单支付成功事件镜像
 *
 * <p>按字段名承接订单域 {@code ORDER_PAY_SUCCESS} 负载，只保留门店累计支付统计所需字段</p>
 */
@Data
public class StoreOrderPaidEvent implements Serializable {

    /**
     * 订单主键
     */
    private Long orderId;

    /**
     * 归属门店主键
     */
    private Long storeId;

    /**
     * 订单类型
     */
    private OrderEnum.OrderType orderType;

    /**
     * 订单实付金额
     */
    private Money payAmount;
}
