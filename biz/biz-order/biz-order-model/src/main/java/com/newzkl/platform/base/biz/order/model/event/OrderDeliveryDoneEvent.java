package com.newzkl.platform.base.biz.order.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 订单全部发货完成事件
 *
 * <p>仅当订单全部有效 SKU 发货完成、主单进入待收货时发布; 部分发货不发布。
 * 负载自包含订单与供应商, 供订阅方按发货时间统计供货订单</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class OrderDeliveryDoneEvent implements Serializable {

    /** 交易单主键 */
    private Long orderId;

    /** 交易单号 */
    private String orderNo;

    /** 归属供应商账号 */
    private Long supplierId;

    /** 订单归属门店 */
    private Long storeId;

    /** 全部发货完成时间 */
    private LocalDateTime occurredAt;

    /**
     * 归属渠道商账号
     * @ext 交易单归属渠道商, 订阅方做渠道/门店维度统计时免反查订单域
     */
    private Long channelId;
}
