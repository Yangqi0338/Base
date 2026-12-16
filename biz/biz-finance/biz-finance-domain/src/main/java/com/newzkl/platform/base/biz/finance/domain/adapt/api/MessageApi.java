package com.newzkl.platform.base.biz.finance.domain.adapt.api;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;

import java.time.LocalDateTime;

/**
 * 消息发送出站端口 (outbound port)
 *
 * @author KC
 */
public interface MessageApi {

    /**
     * 发布渠道商结算分润收益事件
     *
     * @param accountId     归属渠道商账号
     * @param orderId       订单主键(数值型事实单据主键, 供下游明细追溯)
     * @param settleOrderNo 结算单据标识(该笔分润来源的订单号, 供下游日志追溯)
     * @param amount        分润金额(结算入账额)
     * @param orderType     订单类型，用于下游区分会员订单与渠道商采购单
     */
    void publishChannelIncome(Long accountId, Long orderId, String settleOrderNo, Money amount,
                              OrderEnum.OrderType orderType);
}
