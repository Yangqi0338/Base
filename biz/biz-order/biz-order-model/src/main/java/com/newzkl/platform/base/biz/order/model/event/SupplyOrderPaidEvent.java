package com.newzkl.platform.base.biz.order.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 供货订单支付成功事件
 *
 * <p>订单全部支付成功后按"订单 × 供应商"逐条投递: 同一订单含某供应商多件商品只投一条,
 * 语义 = 该供应商本月供货订单 +1, 见 LocalMessageApi#publishSupplyOrderPaid</p>
 *
 * @author KC
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class SupplyOrderPaidEvent implements Serializable {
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
     * 业务真实发生时间(订单支付成功时刻, 由生产方携带)
     */
    private LocalDateTime occurredAt;
}
