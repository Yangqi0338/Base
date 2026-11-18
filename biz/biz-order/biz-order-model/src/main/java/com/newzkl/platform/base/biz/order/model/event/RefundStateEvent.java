package com.newzkl.platform.base.biz.order.model.event;

import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 售后单事件
 *
 * <p>售后单创建成功与状态迁移成功后发布, 订阅方自行按 orderType 与状态过滤。
 * 承载售后单、订单、商品与时间等业务事实, 让订阅方零回查即可处理 —— Base 不感知任何订阅方</p>
 *
 * @author KC
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class RefundStateEvent implements Serializable {

    /**
     * 售后单ID
     */
    private Long refundId;

    /**
     * 订单ID
     */
    private Long orderId;

    /**
     * 订单号
     */
    private String orderNo;

    /**
     * 下单主体账户ID 乐态订单即渠道商
     */
    private Long channelId;

    /**
     * 订单类型
     */
    private OrderEnum.OrderType orderType;

    /**
     * 变更前状态, 创建时为空
     */
    private RefundEnum.State sourceState;

    /**
     * 当前状态
     */
    private RefundEnum.State newState;

    /**
     * 涉及的商品ID, 已去重
     */
    private List<Long> spuIds;

    /**
     * 事件发生时间
     */
    private LocalDateTime occurredAt;

}
