package com.newzkl.platform.base.biz.finance.domain.adapt.api;

import com.newzkl.platform.base.common.core.model.money.Money;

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
     * @param settleOrderNo 结算单据标识(该笔分润来源的结算单, 供下游明细溯源)
     * @param amount        分润金额(结算入账额)
     */
    void publishChannelIncome(Long accountId, String settleOrderNo, Money amount);
}
