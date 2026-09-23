package com.newzkl.platform.base.biz.order.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 供货发货完成事件
 *
 * <p>语义 = 该供应商在该订单上的「等待发货」结束: 订单全部支付成功后的 {@link OrderGoodsSoldEvent} 承接了
 * "订单 × 供应商"的 +1 侧, 本事件在同一粒度上投 -1。触发点有两处(都是"该订单该供应商已无
 * 待发货 SKU 行"):
 * ① 平台发货完成({@code OrderDomainImpl#deliverCreate}, 内部发货页与三方回调共用);
 * ② 退款通过把未发货 SKU 行关闭({@code RefundDomainImpl#skuOrderEditForRefundPass})。</p>
 *
 * <p>未支付订单的取消/超时关闭不会投本事件 —— 那些入口只允许未支付状态, 不会进入"等待发货"口径</p>
 *
 * @author KC
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class SupplyOrderDeliveredEvent implements Serializable {
    /**
     * 订单主键
     */
    private Long orderId;
    /**
     * 归属供应商账号
     * @ext 取自 sku_order.supplier_id, 供订阅方按主体统计而无需反查订单域
     */
    private Long supplierId;
    /**
     * 业务真实发生时间(发货完成时刻 / 退款通过时刻, 由生产方携带)
     */
    private LocalDateTime occurredAt;
}
