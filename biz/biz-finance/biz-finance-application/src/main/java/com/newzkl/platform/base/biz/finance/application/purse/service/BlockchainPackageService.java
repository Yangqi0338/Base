package com.newzkl.platform.base.biz.finance.application.purse.service;

import com.newzkl.platform.base.biz.finance.model.pay.res.BlockchainPackageOrderInfo;
import com.newzkl.platform.base.biz.finance.model.purse.req.BlockchainPackagePurchaseReq;
import com.newzkl.platform.base.common.ddd.facade.OrderPayReq;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;

/**
 * 区块链套餐应用服务
 *
 * <p>上链次数套餐购买编排: 定价编排 + 运营账户动账 + 双槽位额度入账一体。
 * 结构对齐 {@code GoodsSeatService} 席位套餐购买, 科目换 {@code BLOCK_CHAIN};
 * 基础次数入基础槽 ({@code amount}), 赠送次数入赠送槽 ({@code termAmount})</p>
 */
public interface BlockchainPackageService {

    /**
     * 供应商购买区块链套餐 (编排)
     *
     * <p>套餐校验可售与限购后按快照购买。营销金支付: 落支付单拿 tradeNo 作关联键 →
     * 扣营销金 + 双槽位入账 + 支付单置成功, 同一事务; 微信/支付宝: 拉起三方支付,
     * 回调侧 {@link #addBlockchainPackageQuota} 入账</p>
     *
     * @param req 购买入参 (accountId / packageId / payType)
     * @return 三方支付入参; 余额已结算或免费套餐返回 null
     */
    OrderPayReq supplierPurchaseBlockchainPackage(BlockchainPackagePurchaseReq req);

    /**
     * 渠道商购买区块链套餐 (编排)
     *
     * <p>与 {@link #supplierPurchaseBlockchainPackage} 同构, 余额科目换采购金,
     * 身份支持渠道商/脉脉通渠道商</p>
     *
     * @param req 购买入参 (accountId / packageId / payType)
     * @return 三方支付入参; 余额已结算或免费套餐返回 null
     */
    OrderPayReq channelPurchaseBlockchainPackage(BlockchainPackagePurchaseReq req);

    /**
     * 按套餐快照双槽位入账 (支付回调用)
     *
     * <p>基础次数记 {@code PACKAGE_BUY} 流水入基础槽, 赠送次数记 {@code PACKAGE_GIFT}
     * 流水入赠送槽 (永久, 本版无有效期), 共用 joinRecordKey; 入账前兜底补建
     * {@code BLOCK_CHAIN} 科目在户, 不依赖套餐目录当前配置</p>
     *
     * @param accountId     账号ID
     * @param identity      支付单身份
     * @param orderInfo     套餐购买快照
     * @param joinRecordKey 关联键 (支付单号 tradeNo / 免费购买请求号)
     */
    void addBlockchainPackageQuota(Long accountId, AccountEnum.Identity identity,
                                   BlockchainPackageOrderInfo orderInfo, String joinRecordKey);
}
