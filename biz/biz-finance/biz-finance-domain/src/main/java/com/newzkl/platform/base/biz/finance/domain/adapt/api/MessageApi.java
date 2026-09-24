package com.newzkl.platform.base.biz.finance.domain.adapt.api;

import com.newzkl.platform.base.common.core.model.money.Money;

import java.time.LocalDateTime;

/**
 * 消息发送出站端口 (outbound port)
 *
 * <p>迁移: 原 scm-message 直连 MQ 发送; 中台化后 domain 只依赖端口, 由 infra 经 core-mq 实现</p>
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
