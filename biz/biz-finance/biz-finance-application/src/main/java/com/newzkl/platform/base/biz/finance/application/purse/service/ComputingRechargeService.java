package com.newzkl.platform.base.biz.finance.application.purse.service;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.OrderPayReq;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;

import java.math.RoundingMode;

/**
 * 算力充值应用服务
 *
 * @author KC
 */
public interface ComputingRechargeService {

    /**
     * 算力充值动账备注 (营销金扣款流水用)
     *
     * <p>同时写明充值元金额与到账算力值, 避免算力流水被误读为人民币金额</p>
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
     * 算力入账动账备注
     *
     * <p>结构固定为「关联单号 + 充值金额 + 备注」, 充值金额固定两位小数并带 ¥</p>
     *
     * @param tradeNo        支付单号
     * @param rechargeAmount 充值金额 (元)
     * @param payRemark      支付方式备注
     * @return 动账备注, 如「关联单号:{T1},充值金额:{¥100.00},备注:{运营账户支付}」
     */
    static String alterRemark(String tradeNo, Money rechargeAmount, String payRemark) {
        String yuan = rechargeAmount == null
                ? "0.00" : rechargeAmount.getAmount().setScale(2, RoundingMode.HALF_UP).toPlainString();
        return "关联单号:{" + tradeNo + "},充值金额:{¥" + yuan + "},备注:{" + payRemark + "}";
    }

    /**
     * 支付方式展示文案
     *
     * @param payType 支付方式
     * @return 备注文案, 未知方式回落枚举展示名
     */
    static String payRemark(PaymentEnum.PayType payType) {
        if (payType == null) {
            return "在线支付";
        }
        return switch (payType) {
            case MARKETING -> "运营账户支付";
            case WX -> "微信支付";
            case ALIPAY -> "支付宝支付";
            case WX_WEB -> "微信网页支付";
            default -> payType.getValue();
        };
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
