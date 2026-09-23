package com.newzkl.platform.base.biz.finance.domain.adapt.api;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;

/**
 * 账户域跨服务出站端口 (outbound port)
 *
 * <p>迁移: 原直连 {@code com.zkl.scm.user.rpc.facade.IAccountFacade};
 * 中台化后跨域只经端口, 由入口 starter 侧远程 consumer 覆盖默认实现。</p>
 *
 * @author KC
 */
public interface OrderApi {


    void orderChannelPay(AccountEnum.Identity identity, String orderNo);

    /**
     * 会订货订单支付成功处理
     *
     * @param orderId 订单id
     * @return 该订单归属渠道商账号(渠道分销来源), 无渠道来源为 null; BI 支付事件按此归属
     */
    Long orderMemberPay(Long orderId);

    /**
     * 按交易单号反查订单主键
     *
     * @param orderNo 交易单号 (order 表 order_no)
     * @return 订单主键, 未命中返回 null
     */
    Long orderIdByOrderNo(AccountEnum.Identity identity,String orderNo);
}
