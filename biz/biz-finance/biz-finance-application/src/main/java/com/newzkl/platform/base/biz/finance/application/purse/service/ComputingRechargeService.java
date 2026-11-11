package com.newzkl.platform.base.biz.finance.application.purse.service;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.OrderPayReq;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;

/**
 * 算力充值应用服务
 *
 * @author KC
 */
public interface ComputingRechargeService {

    /**
     * 供应商算力充值: 按支付方式分流营销金即时结算与三方支付
     *
     * <p>营销金 (PURCHASE) 即时结算: 单事务内落支付单、扣营销金、换算加算力、支付单置成功,
     * 返回 null 由调用方回余额支付结果; 三方支付 (微信/支付宝) 返回支付入参由调用方拉起支付,
     * 动账留给回调</p>
     *
     * @param rechargeAmount 充值金额 (元)
     * @param payType        支付方式
     * @return 三方支付返回支付入参; 营销金余额支付返回 null
     */
    OrderPayReq supplierComputingRecharge(Money rechargeAmount, PaymentEnum.PayType payType);
}
