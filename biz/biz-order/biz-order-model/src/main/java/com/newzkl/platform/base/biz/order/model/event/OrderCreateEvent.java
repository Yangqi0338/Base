package com.newzkl.platform.base.biz.order.model.event;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 订单创建(下单)事件
 *
 * <p>订单构建即投递(订单状态 NEW, 非已支付), 语义 = 平台「订单数」+1, 仅增不减,
 * 见 LocalMessageApi#publishOrderCreated。</p>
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
     * 订单交易额(下单时, 由调用方携带)
     */
    private Money amount;
    /**
     * 业务真实发生时间(下单时刻, 由生产方携带)
     */
    private LocalDateTime occurredAt;
}