package com.newzkl.platform.base.biz.finance.application.purse.service;

import com.newzkl.platform.base.biz.finance.model.pay.res.ComputingPackageOrderInfo;
import com.newzkl.platform.base.biz.finance.model.purse.req.SupplierPurchaseComputingPackageReq;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.OrderPayReq;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;

import java.math.RoundingMode;

/**
 * 算力套餐应用服务
 *
 * <p>算力获取统一走套餐购买; 旧金额充值入口已下线, 仅保留历史待支付单回调兼容</p>
 */
public interface ComputingRechargeService {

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
     * 供应商购买算力套餐
     *
     * <p>营销金 (MARKETING) 即时结算: 单事务内落支付单、扣营销金、按套餐额度加算力、支付单置成功,
     * 返回 null 由调用方回余额支付结果; 三方支付返回支付入参, 动账留给回调</p>
     *
     * @param req 套餐ID + 支付方式
     * @return 三方支付返回支付入参; 营销金余额或免费套餐返回 null
     */
    OrderPayReq purchaseComputingPackage(SupplierPurchaseComputingPackageReq req);

    /**
     * 按订单快照加算力套餐额度
     *
     * <p>余额支付与三方回调共用: 基础额度记 PACKAGE_BUY, 赠送额度记 PACKAGE_GIFT;
     * 赠送额度按 validityHours 走限时金额, 为空则永久有效</p>
     *
     * @param accountId     供应商ID
     * @param identity      支付单身份
     * @param orderInfo     算力套餐订单快照
     * @param joinRecordKey 关联键 (支付单号 / 免费购买请求号)
     */
    void addComputingPackageQuota(Long accountId, AccountEnum.Identity identity,
                                  ComputingPackageOrderInfo orderInfo, String joinRecordKey);
}
