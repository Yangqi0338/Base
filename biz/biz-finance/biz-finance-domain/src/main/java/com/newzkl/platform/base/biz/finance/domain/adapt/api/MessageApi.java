package com.newzkl.platform.base.biz.finance.domain.adapt.api;

import java.math.BigDecimal;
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
     * 发送商品订单支付成功消息
     *
     * <p>触发 biz-order 侧 {@code OrderPaySuccessConsumer} 的异步编排链
     * (渠道商余额支付/会员支付成功/门店客户支付/账户升级)</p>
     *
     * @param orderId 商品订单ID
     * @param occurredAt 业务真实发生时间(支付成功时刻)
     */
    void sendGoodsPaySuccess(Long orderId, LocalDateTime occurredAt);

    /**
     * 发布采购金余额变动事件
     *
     * @param accountId 余额归属账户(渠道商账号)
     * @param delta 余额变动额(元), 带符号: 入账为正, 出账为负
     */
    void publishPurchaseBalanceChange(Long accountId, BigDecimal delta);
}
