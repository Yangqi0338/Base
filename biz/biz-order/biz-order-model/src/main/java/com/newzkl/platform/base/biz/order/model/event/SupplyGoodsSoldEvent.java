package com.newzkl.platform.base.biz.order.model.event;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 供货商品销售事件(售出 / 退款共用负载)
 *
 * <p>两个 tag 共用一个负载, 方向由 tag 决定(与 SKU 增删共用 {@code SkuEditEvent} 同理):
 * <ul>
 *   <li>{@code order:supply:sold} 商品售出(订单全部支付成功) → 该供应商该商品销量/销售额 +;</li>
 *   <li>{@code order:supply:sold-refund} 商品退款(退款通过) → 该供应商该商品销量/销售额 -。</li>
 * </ul>
 * 粒度 = **供应商 × SPU**: 同一 SPU 的多个 SKU 行在投递前已按 SPU 聚合, 订阅方按 supplierId 归集,
 * 无需反查商品域或订单域</p>
 *
 * @author KC
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class SupplyGoodsSoldEvent implements Serializable {
    /**
     * 归属供应商账号
     * @ext 取自 sku_order.supplier_id / refund.supplier_id
     */
    private Long supplierId;
    /**
     * 商品(SPU)主键
     */
    private Long spuId;
    /**
     * 订单主键(售出事件填, 事实单据 = 订单)
     * @ext 退款事件为 null; 早期消息无此字段, 下游按 null 兼容
     */
    private Long orderId;
    /**
     * 售后单主键(退款事件填, 事实单据 = 售后单)
     * @ext 售出事件为 null; 早期消息无此字段, 下游按 null 兼容
     */
    private Long refundId;
    /**
     * 件数(正数; 方向由 tag 决定)
     */
    private Integer count;
    /**
     * 供货额(正数; 方向由 tag 决定)
     * @ext 取自 sku_order.supplier_amount / refund.item[].supplierAmount
     */
    private Money salesAmount;
    /**
     * 业务真实发生时间(支付成功时刻 / 退款通过时刻, 由生产方携带)
     */
    private LocalDateTime occurredAt;
}
