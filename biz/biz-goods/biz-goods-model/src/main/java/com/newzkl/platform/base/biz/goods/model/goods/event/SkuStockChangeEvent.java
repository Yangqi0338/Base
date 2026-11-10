package com.newzkl.platform.base.biz.goods.model.goods.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * SKU 库存变更事件
 *
 * <p>库存发生原子变更时投递，订阅方按 tag {@code stock:change} 消费</p>
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SkuStockChangeEvent {

    /**
     * SKU ID
     */
    private Long skuId;

    /**
     * SPU ID（冗余，供订阅方聚合商品维度使用）
     */
    private Long spuId;

    /**
     * 库存变更量（负数=扣减，正数=增加）
     */
    private Integer delta;

    /**
     * 关联单号（订单号；其他来源可为空）
     */
    private String orderNo;

    /**
     * 事件发生时间
     */
    private LocalDateTime occurredAt;
}
