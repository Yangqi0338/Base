package com.newzkl.platform.base.biz.finance.application.purse.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.finance.application.purse.service.ComputingRechargeService;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.VirtualPackageApi;
import com.newzkl.platform.base.biz.finance.domain.pay.service.PaymentDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.PackagePurchaseRecordDomain;
import com.newzkl.platform.base.biz.finance.model.pay.res.ComputingPackageOrderInfo;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.PackagePurchaseRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.SupplierPurchaseComputingPackageReq;
import com.newzkl.platform.base.biz.finance.model.purse.vo.TermAmountVO;
import com.newzkl.platform.base.biz.market.facade.model.VirtualPackageFacadeVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
import com.newzkl.platform.base.common.ddd.facade.OrderPayReq;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.constant.PackageErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.PackageEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 算力套餐应用服务实现
 *
 * <p>事务上移 application 理由: 营销金兑换为跨科目编排 (落支付单 + 扣营销金 + 加算力 +
 * 支付单置成功), 需单事务保证要么全成要么全回滚; 三方支付分支无动账, 事务内仅落支付单</p>
 *
 * @author KC
 */
@Service
@RequiredArgsConstructor
public class ComputingRechargeServiceImpl implements ComputingRechargeService {

    private final AccountPurseDomain accountPurseDomain;
    private final PaymentDomain paymentDomain;
    private final VirtualPackageApi virtualPackageApi;
    private final PackagePurchaseRecordDomain packagePurchaseRecordDomain;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderPayReq purchaseComputingPackage(SupplierPurchaseComputingPackageReq req) {
        Long supplierId = req.getSupplierId();
        ThrowsException.isNull(supplierId, BaseErrorCode.PARAM, "供应商ID不能为空");
        PaymentEnum.PayType payType = req.getPayType();
        boolean tripartite = PaymentEnum.PayType.WX == payType || PaymentEnum.PayType.ALIPAY == payType
                || PaymentEnum.PayType.WX_WEB == payType;
        ThrowsException.isTrue(PaymentEnum.PayType.MARKETING != payType && !tripartite, BaseErrorCode.PARAM,
                "不支持的支付方式, 余额支付请使用营销金");

        VirtualPackageFacadeVO computingPackage = loadComputingPackage(supplierId, req.getComputingPackageId());
        ComputingPackageOrderInfo orderInfo = buildOrderInfo(computingPackage);
        Money packagePrice = computingPackage.getPackagePrice();
        if (Money.isNull(packagePrice) || !packagePrice.greaterThanZero()) {
            // 免费套餐无支付单, 用购买单号作为额度流水与限购计数键
            addComputingPackageQuota(supplierId, AccountEnum.Identity.SUPPLIER, orderInfo,
                    orderInfo.getPurchaseNo(), payType);
            recordPackagePurchaseSuccess(supplierId, orderInfo);
            return null;
        }

        OrderPayReq orderPayReq = buildOrderPayReq(supplierId, computingPackage, orderInfo, payType);
        if (PaymentEnum.PayType.MARKETING == payType) {
            String tradeNo = paymentDomain.saveOrderPayRecord(orderPayReq, null);
            boolean paid = deductMarketingAndAddComputing(supplierId, packagePrice, orderInfo, tradeNo);
            ThrowsException.isFalse(paid, BaseErrorCode.PARAM, "营销金余额不足");
            recordPackagePurchaseSuccess(supplierId, orderInfo);
            if (!paymentDomain.alterPayState(tradeNo, null)) {
                throw new PlatformException(BaseErrorCode.SERVER, "支付单状态更新失败");
            }
            return null;
        }
        // 三方支付下单预占: 与支付单同事务写入, 支付窗口内同样占用限购
        packagePurchaseRecordDomain.reserve(buildPurchaseRecordReq(supplierId, orderInfo));
        return orderPayReq;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addComputingPackageQuota(Long accountId, AccountEnum.Identity identity,
                                         ComputingPackageOrderInfo orderInfo, String joinRecordKey,
                                         PaymentEnum.PayType payType) {
        PurseEnum.User purseUser = PurseEnum.User.getByRole(identity);
        ThrowsException.isNull(purseUser, BaseErrorCode.PARAM, "当前身份不支持算力入账");
        ThrowsException.isTrue(PurseEnum.User.SUPPLIER != purseUser, BaseErrorCode.PARAM, "算力套餐仅支持供应商");

        // 基础额度与赠送额度备注口径一致, 两条流水的区分靠交易类型
        String remark = packageRemark(joinRecordKey, orderInfo.getPackageName(), orderInfo.getPurchasePrice(),
                payType);
        Long baseQuota = orderInfo.getBaseQuota();
        if (baseQuota != null && baseQuota > 0) {
            AccountPurseAlterRecordReq baseReq = buildRecordReq(accountId, PurseEnum.Type.COMPUTING,
                    Money.of(baseQuota), PurseEnum.AlterType.PACKAGE_BUY, orderInfo.getPackageId(), joinRecordKey,
                    remark);
            addQuota(baseReq, baseQuota, orderInfo.getBaseValidityHours(), PurseEnum.TermType.BASE);
        }

        Long giftQuota = orderInfo.getGiftQuota();
        if (giftQuota != null && giftQuota > 0) {
            AccountPurseAlterRecordReq giftReq = buildRecordReq(accountId, PurseEnum.Type.COMPUTING,
                    Money.of(giftQuota), PurseEnum.AlterType.PACKAGE_GIFT, orderInfo.getPackageId(), joinRecordKey,
                    remark);
            Integer giftValidity = orderInfo.getGiftValidityHours() != null
                    ? orderInfo.getGiftValidityHours() : orderInfo.getValidityHours();
            addQuota(giftReq, giftQuota, giftValidity, PurseEnum.TermType.GIFT);
        }
    }

    /**
     * 按有效期写入额度
     *
     * <p>赠送额度始终落 GIFT 明细 (有效期为空时 time 为空), 用于基础/赠送拆分;
     * 基础额度仅在有效期非空时落 BASE 限时明细, 否则走普通入账</p>
     *
     * @param req           额度流水请求
     * @param quota         额度
     * @param validityHours 有效期小时数 (null 或 <=0 表示永久)
     * @param termType      额度类型
     */
    private void addQuota(AccountPurseAlterRecordReq req, long quota, Integer validityHours,
                          PurseEnum.TermType termType) {
        boolean limited = validityHours != null && validityHours > 0;
        if (limited || PurseEnum.TermType.GIFT == termType) {
            TermAmountVO expire = new TermAmountVO();
            expire.setType(termType);
            expire.setTime(limited ? LocalDateTime.now().plusHours(validityHours) : null);
            expire.setAmount(Money.of(quota));
            expire.setTotalAmount(Money.of(quota));
            req.setExpire(expire);
            accountPurseDomain.addAmountWithTerm(req);
            return;
        }
        accountPurseDomain.addAmount(req);
    }

    /**
     * 校验算力套餐可售与限购
     *
     * @param supplierId  供应商ID
     * @param packageId   套餐ID
     * @return 套餐快照
     */
    private VirtualPackageFacadeVO loadComputingPackage(Long supplierId, Long packageId) {
        VirtualPackageFacadeVO computingPackage = virtualPackageApi.getPackage(packageId);
        ThrowsException.isNull(computingPackage, PackageErrorCode.PACKAGE_NOT_FOUND, "套餐不存在");
        ThrowsException.isTrue(PackageEnum.Type.COMPUTING != computingPackage.getPackageType(),
                BaseErrorCode.PARAM, "所选套餐不是算力套餐");
        boolean onSale = CommonEnum.YesOrNo.YES == computingPackage.getState();
        boolean scopeAllowed = computingPackage.getSaleScope() != null
                && computingPackage.getSaleScope().contains(AccountEnum.Identity.SUPPLIER);
        ThrowsException.isFalse(onSale && scopeAllowed, PackageErrorCode.PACKAGE_NOT_SALE);
        checkPackagePurchaseLimit(supplierId, computingPackage);
        return computingPackage;
    }

    /**
     * 按限购维度统计已购次数
     *
     * @param supplierId       供应商ID
     * @param computingPackage 套餐快照
     */
    private void checkPackagePurchaseLimit(Long supplierId, VirtualPackageFacadeVO computingPackage) {
        Integer purchaseLimit = computingPackage.getPurchaseLimit();
        if (purchaseLimit == null) {
            return;
        }
        List<Long> packageIds = PackageEnum.LimitDimension.ACCOUNT_TYPE == computingPackage.getLimitDimension()
                ? virtualPackageApi.listPackageIds(computingPackage.getPackageType())
                : List.of(computingPackage.getId());
        long purchasedCount = packagePurchaseRecordDomain.countPurchased(supplierId, PurseEnum.User.SUPPLIER,
                packageIds);
        ThrowsException.isTrue(purchasedCount >= purchaseLimit,
                PackageErrorCode.PACKAGE_PURCHASE_LIMIT_EXCEEDED);
    }

    /**
     * 套餐快照转订单快照
     *
     * @param computingPackage 套餐快照
     * @return 订单快照
     */
    private ComputingPackageOrderInfo buildOrderInfo(VirtualPackageFacadeVO computingPackage) {
        ComputingPackageOrderInfo orderInfo = new ComputingPackageOrderInfo();
        orderInfo.setPackageId(computingPackage.getId());
        orderInfo.setPackageName(computingPackage.getPackageName());
        orderInfo.setPurchasePrice(computingPackage.getPackagePrice());
        orderInfo.setBaseQuota(computingPackage.getBaseQuota());
        orderInfo.setGiftQuota(computingPackage.getGiftQuota());
        orderInfo.setBaseValidityHours(computingPackage.getBaseValidityHours());
        orderInfo.setGiftValidityHours(computingPackage.getGiftValidityHours());
        // 购买单号随订单快照与支付单号下发, 回调按此确认购买记录
        orderInfo.setPurchaseNo(String.valueOf(SnowflakeGenerator.getSnowflakeId()));
        orderInfo.setBuyerNickname(SecurityUtils.getUsername());
        return orderInfo;
    }

    /**
     * 免费与余额购买成功后写入购买成功记录
     *
     * @param accountId 账号ID
     * @param orderInfo 订单快照
     */
    private void recordPackagePurchaseSuccess(Long accountId, ComputingPackageOrderInfo orderInfo) {
        packagePurchaseRecordDomain.recordSuccess(buildPurchaseRecordReq(accountId, orderInfo));
    }

    /**
     * 组装购买记录请求
     *
     * @param accountId 账号ID
     * @param orderInfo 订单快照
     * @return 购买记录请求
     */
    private PackagePurchaseRecordReq buildPurchaseRecordReq(Long accountId, ComputingPackageOrderInfo orderInfo) {
        PackagePurchaseRecordReq recordReq = new PackagePurchaseRecordReq();
        recordReq.setPackageId(orderInfo.getPackageId());
        recordReq.setPackageName(orderInfo.getPackageName());
        recordReq.setPackageType(PackageEnum.Type.COMPUTING);
        recordReq.setAccountId(accountId);
        recordReq.setAccountType(PurseEnum.User.SUPPLIER);
        recordReq.setNickname(orderInfo.getBuyerNickname());
        recordReq.setPurchasePrice(orderInfo.getPurchasePrice());
        recordReq.setPurchaseNo(orderInfo.getPurchaseNo());
        return recordReq;
    }

    /**
     * 组装算力套餐支付入参
     *
     * @param supplierId       供应商ID
     * @param computingPackage 套餐快照
     * @param orderInfo        订单快照
     * @param payType          支付方式
     * @return 支付入参
     */
    private OrderPayReq buildOrderPayReq(Long supplierId, VirtualPackageFacadeVO computingPackage,
                                         ComputingPackageOrderInfo orderInfo, PaymentEnum.PayType payType) {
        Money packagePrice = computingPackage.getPackagePrice();
        OrderPayReq req = new OrderPayReq();
        req.setOrderNo(StrUtil.isBlank(orderInfo.getPurchaseNo())
                ? String.valueOf(SnowflakeGenerator.getSnowflakeId()) : orderInfo.getPurchaseNo());
        req.setConsumeType(EarningsEnum.ConsumeType.COMPUTING_PACKAGE);
        req.setOrderAmount(packagePrice);
        req.setPayAmount(packagePrice);
        req.setOrderInfo(JSONUtil.toJsonStr(orderInfo));
        req.setGoodsInfo(computingPackage.getPackageName());
        req.setAccountId(supplierId);
        req.setAccountName(SecurityUtils.getUsername());
        req.setPayType(payType);
        req.setIdentity(AccountEnum.Identity.SUPPLIER);
        return req;
    }

    /**
     * 扣营销金 + 按套餐额度加算力, 营销金不足返回 false
     *
     * @param supplierId 供应商ID
     * @param totalFee   套餐价格
     * @param orderInfo  订单快照
     * @param tradeNo    支付单号
     * @return 扣款成功返回 true
     */
    private boolean deductMarketingAndAddComputing(Long supplierId, Money totalFee,
                                                   ComputingPackageOrderInfo orderInfo, String tradeNo) {
        try {
            accountPurseDomain.subAmount(buildRecordReq(supplierId, PurseEnum.Type.MARKETING, totalFee,
                    PurseEnum.AlterType.COMPUTING_RECHARGE, orderInfo.getPackageId(), tradeNo,
                    "购买算力套餐[" + orderInfo.getPackageName() + "]，扣营销金"
                            + totalFee.getAmount().stripTrailingZeros().toPlainString() + "元"));
        } catch (PlatformException | BusinessException e) {
            return false;
        }
        addComputingPackageQuota(supplierId, AccountEnum.Identity.SUPPLIER, orderInfo, tradeNo,
                PaymentEnum.PayType.MARKETING);
        return true;
    }

    /**
     * 套餐动账备注: 基础额度与赠送额度格式一致, 交易类型列负责区分
     *
     * @param tradeNo     支付单号
     * @param packageName 套餐名称
     * @param payAmount   订单实付金额 (元)
     * @param payType     支付方式
     * @return 动账备注, 如「关联单号:{T1},套餐:{算力包},金额:{¥100.00},支付类型:{微信}」
     */
    private static String packageRemark(String tradeNo, String packageName, Money payAmount,
                                        PaymentEnum.PayType payType) {
        String yuan = Money.isNull(payAmount)
                ? "0.00" : payAmount.getAmount().setScale(2, RoundingMode.HALF_UP).toPlainString();
        String payTypeName = payType == null ? "" : payType.getValue();
        return "关联单号:{" + tradeNo + "},套餐:{" + packageName + "},金额:{¥" + yuan
                + "},支付类型:{" + payTypeName + "}";
    }

    /**
     * 组装账户变动记录请求
     *
     * @param accountId     账号ID
     * @param purseType     动账科目
     * @param amount        变动额度 (营销金为元金额, 算力为算力整值)
     * @param alterType     变动类型
     * @param joinRecordId  数值关联主键 (套餐ID)
     * @param joinRecordKey 关联键
     * @param remark        动账备注
     * @return 变动记录请求
     */
    private AccountPurseAlterRecordReq buildRecordReq(Long accountId, PurseEnum.Type purseType, Money amount,
                                                      PurseEnum.AlterType alterType, Long joinRecordId,
                                                      String joinRecordKey, String remark) {
        AccountPurseAlterRecordReq req = new AccountPurseAlterRecordReq();
        req.setAccountId(accountId);
        req.setAccountType(PurseEnum.User.SUPPLIER);
        req.setPurseType(purseType);
        req.setAmount(amount);
        req.setAlterType(alterType);
        req.setJoinRecordId(joinRecordId);
        req.setJoinRecordKey(joinRecordKey);
        req.setRemark(remark);
        return req;
    }
}
