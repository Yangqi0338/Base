package com.newzkl.platform.base.biz.order.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单创建(下单)事件
 *
 * <p>订单构建即投递(订单状态 NEW, 非已支付), 语义 = 平台「订单数」+1, 仅增不减,
 * 见 LocalMessageApi#publishOrderCreated。admin 首页实时概况 OverviewDO.orderCount 消费。</p>
 *
 * @author KC
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class OrderCreateEvent implements Serializable {
    /**
     * 订单主键
     */
    private Long orderId;
    /**
     * 订单交易额(元, 下单时, 由调用方携带)
     */
    private BigDecimal amount;
    /**
     * 业务真实发生时间(下单时刻, 由生产方携带)
     */
    private LocalDateTime occurredAt;
}