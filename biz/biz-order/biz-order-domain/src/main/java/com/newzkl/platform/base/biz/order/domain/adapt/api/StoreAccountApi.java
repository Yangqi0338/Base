package com.newzkl.platform.base.biz.order.domain.adapt.api;

import com.newzkl.platform.base.common.core.model.money.Money;

/**
 * 门店客户出站端口
 *
 * <p>订单支付成功时向门店域通告会员支付事件: 首次支付建立门店与会员绑定, 已有绑定不重复新增</p>
 *
 * @author KC
 */
public interface StoreAccountApi {

    /**
     * 门店客户支付事件
     *
     * @param storeId   门店id
     * @param accountId 会员账号id
     * @param payAmount 支付金额
     */
    void storeAccountPay(Long storeId, Long accountId, Money payAmount);
}
