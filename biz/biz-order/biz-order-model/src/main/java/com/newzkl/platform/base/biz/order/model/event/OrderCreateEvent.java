package com.newzkl.platform.base.biz.order.model.event;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 会员订单正式提交事件
 *
 * <p>仅在会员订单正式落库后投递(订单状态 NEW, 非已支付), 语义 = 会员正式单「订单数」+1,
 * 仅增不减, 见 LocalMessageApi#publishOrderCreated。</p>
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
     * 渠道商账号
     */
    private Long channelId;
    /**
     * 门店主键
     */
    private Long storeId;
    /**
     * 订单交易额(正式提交时, 由调用方携带)
     */
    private Money amount;
    /**
     * 业务真实发生时间(正式提交时刻, 由生产方携带)
     */
    private LocalDateTime occurredAt;
}