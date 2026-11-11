package com.newzkl.platform.base.biz.finance.application.purse.service;

import cn.hutool.core.util.StrUtil;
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
     * 算力充值动账备注
     *
     * <p>余额支付与三方回调共用同一口径, 同时写明充值元金额与到账算力值,
     * 避免算力流水被误读为人民币金额</p>
     *
     * @param rechargeAmount 充值金额 (元)
     * @param computing      到账算力值
     * @return 动账备注, 如「充值100元，到账10000算力」
     */
    static String rechargeRemark(Money rechargeAmount, long computing) {
        String yuan = rechargeAmount == null
                ? "0" : rechargeAmount.getAmount().stripTrailingZeros().toPlainString();
        return StrUtil.format("充值{}元，到账{}算力", yuan, computing);
    }

    /**
     * 供应商算力充值: 按支付方式分流营销金即时结算与三方支付
     *
     * <p>营销金 (MARKETING) 即时结算: 单事务内落支付单、扣营销金、换算加算力、支付单置成功,
     * 返回 null 由调用方回余额支付结果; 三方支付 (微信/支付宝) 返回支付入参由调用方拉起支付,
     * 动账留给回调</p>
     *
     * @param rechargeAmount 充值金额 (元)
     * @param payType        支付方式
     * @return 三方支付返回支付入参; 营销金余额支付返回 null
     */
    OrderPayReq supplierComputingRecharge(Money rechargeAmount, PaymentEnum.PayType payType);
}
