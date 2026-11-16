package com.newzkl.platform.base.biz.finance.application.purse.service;

import com.newzkl.platform.base.biz.finance.model.pay.res.ComputingPackageOrderInfo;
import com.newzkl.platform.base.biz.finance.model.purse.req.SupplierPurchaseComputingPackageReq;
import com.newzkl.platform.base.common.ddd.facade.OrderPayReq;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;

/**
 * 算力套餐应用服务
 *
 * <p>算力获取统一走套餐购买; 旧金额充值入口及其回调入账分支已下线</p>
 */
public interface ComputingRechargeService {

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
     * 赠送额度统一走限时充值路径入赠送槽, validityHours 为空时 time 为空表示永久</p>
     *
     * @param accountId     供应商ID
     * @param identity      支付单身份
     * @param orderInfo     算力套餐订单快照
     * @param joinRecordKey 关联键 (支付单号 / 免费购买请求号)
     * @param payType       支付方式
     */
    void addComputingPackageQuota(Long accountId, AccountEnum.Identity identity,
                                  ComputingPackageOrderInfo orderInfo, String joinRecordKey,
                                  PaymentEnum.PayType payType);
}
