package com.newzkl.platform.base.biz.finance.domain.adapt.api;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;

import java.time.LocalDateTime;

/**
 * 通知域跨服务出站端口 (outbound port)
 *
 * @author KC
 */
public interface NotifyApi {

    /**
     * 支付成功通知
     *
     * @param orderId    订单id
     * @param amount     交易额
     * @param channelId  归属渠道商账号(该订单的渠道分销来源), 无渠道来源为 null
     * @param occurredAt 业务真实发生时间(支付成功时刻)
     */
    void orderPaySuccess(Long orderId, Money amount, Long channelId, LocalDateTime occurredAt);
}
