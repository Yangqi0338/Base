package com.newzkl.platform.base.biz.order.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 发起售后申请事件
 *
 * <p>语义 = 该供应商「进行中售后单」+1。买家/渠道商提交售后单成功({@code RefundDomainImpl#refundCreate})
 * 后按售后单投递, 一条消息 = 一张售后单; 与 {@link RefundFinishEvent}(终态 -1)成对</p>
 *
 * @author KC
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class RefundApplyEvent implements Serializable {
    /**
     * 售后单主键
     */
    private Long refundId;
    /**
     * 订单主键(spu_order_id 列, 值同交易单 id)
     */
    private Long orderId;
    /**
     * 归属供应商账号
     * @ext 取自 refund.supplier_id, 供订阅方按主体统计而无需反查订单域
     */
    private Long supplierId;
    /**
     * 业务真实发生时间(售后申请时刻, 由生产方携带)
     */
    private LocalDateTime occurredAt;
}
