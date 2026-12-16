package com.newzkl.platform.base.biz.finance.model.event;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 渠道商结算分润收益事件
 * @ext 渠道商结算时 GOODS_INCOME 分润入账投递, 下游按增量累计今日/昨日收益
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ChannelIncomeEvent implements Serializable {

    /** 归属渠道商账号 */
    private Long accountId;

    /** 订单主键(数值型事实单据主键, 供下游明细追溯) */
    private Long orderId;

    /** 结算单据标识(该笔分润来源的订单号, 供下游日志追溯) */
    private String settleOrderNo;

    /** 分润金额(结算入账额) */
    private Money amount;

    /** 订单类型，用于下游区分会员订单与渠道商采购单 */
    private OrderEnum.OrderType orderType;

    /** 业务真实发生时间(分润入账时刻, 由生产方携带) */
    private LocalDateTime occurredAt;
}