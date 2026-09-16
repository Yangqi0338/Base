package com.newzkl.platform.base.biz.order.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 售后结束事件
 *
 * <p>语义 = 该供应商「进行中售后单」-1。售后单进入**终态**时投递, 终态有三类:
 * 已完成({@code RefundEnum.State.SUCCESS} 10) / 已拒绝({@code REFUSE} -2) / 已关闭({@code CLOSE} -4)。
 * 与 {@link RefundApplyEvent}(发起 +1)成对, 粒度同为一单一消息</p>
 *
 * <p>投递点: {@code RefundDomainImpl} 的 refuseAudit / refuseRefundFreight / stopAudit /
 * platformExecute(驳回) / sellAfterRefundNotify(退款完成)</p>
 *
 * @author KC
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class RefundFinishEvent implements Serializable {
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
     * 终态 code(订阅方只做 -1, 该字段供排查"因何结束")
     * @ext 取值表 {@code RefundEnum.State}: 10 已完成 / -2 已拒绝 / -4 已关闭
     */
    private Integer refundState;
    /**
     * 业务真实发生时间(进入终态时刻, 由生产方携带)
     */
    private LocalDateTime occurredAt;
}
