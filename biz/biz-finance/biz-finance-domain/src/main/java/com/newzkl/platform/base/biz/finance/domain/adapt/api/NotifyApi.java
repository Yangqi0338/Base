package com.newzkl.platform.base.biz.finance.domain.adapt.api;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 账户域跨服务出站端口 (outbound port)
 *
 * <p>迁移: 原直连 {@code com.zkl.scm.user.rpc.facade.IAccountFacade};
 * 中台化后跨域只经端口, 由入口 starter 侧远程 consumer 覆盖默认实现。</p>
 *
 * @author KC
 */
public interface NotifyApi {

    /**
     * 支付成功通知
     *
     * @param identity   支付单身份(余额扣减钱包主体), 存量单无身份沿用 CHANNEL
     * @param orderId    订单id
     * @param amount     交易额(元), BI OverviewDO gmv 增量
     * @param channelId  归属渠道商账号(该订单的渠道分销来源), 无渠道来源为 null; BI 渠道商订单按此归属
     * @param occurredAt 业务真实发生时间(支付成功时刻)
     */
    void orderPaySuccess(AccountEnum.Identity identity, Long orderId, BigDecimal amount, Long channelId, LocalDateTime occurredAt);
}
