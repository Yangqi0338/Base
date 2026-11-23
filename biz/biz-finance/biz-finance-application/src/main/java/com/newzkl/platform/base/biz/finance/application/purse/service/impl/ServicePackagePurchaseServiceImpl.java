package com.newzkl.platform.base.biz.finance.application.purse.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.account.facade.model.AccountEntitlementActivateRpcReq;
import com.newzkl.platform.base.biz.account.facade.model.AccountEntitlementRpcVO;
import com.newzkl.platform.base.biz.account.facade.model.PrivilegeLevelRpcVO;
import com.newzkl.platform.base.biz.finance.application.purse.service.ServicePackagePurchaseService;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountEntitlementApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.VirtualPackageApi;
import com.newzkl.platform.base.biz.finance.domain.pay.service.PaymentDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.PackagePurchaseRecordDomain;
import com.newzkl.platform.base.biz.finance.model.pay.res.ServicePackageOrderInfo;
import com.newzkl.platform.base.biz.finance.model.pay.res.TradeOrderInfoRes;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.PackagePurchaseRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.ServicePackagePurchaseReq;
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
import com.newzkl.platform.base.common.ddd.model.constant.EntitlementErrorCode;
import com.newzkl.platform.base.common.ddd.model.constant.PackageErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.PackageEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * 服务套餐购买应用服务实现
 *
 * <p>事务上移 application 理由: 营销金分支需要支付单、扣款、权益激活与支付单置成功同一事务;
 * 三方分支仅落支付单</p>
 *
 * @author KC
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ServicePackagePurchaseServiceImpl implements ServicePackagePurchaseService {

    private static final AccountEnum.Client CLIENT = AccountEnum.Client.SUPPLIER;

    private static final AccountEnum.Identity IDENTITY = AccountEnum.Identity.SUPPLIER;

    private static final PrivilegeEnum.PlanType PLAN_TYPE = PrivilegeEnum.PlanType.ENTERPRISE_SERVICE;

    private final AccountPurseDomain accountPurseDomain;
    private final PaymentDomain paymentDomain;
    private final VirtualPackageApi virtualPackageApi;
    private final AccountEntitlementApi accountEntitlementApi;
    private final PackagePurchaseRecordDomain packagePurchaseRecordDomain;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderPayReq purchase(ServicePackagePurchaseReq req) {
        Long supplierId = req.getSupplierId();
        ThrowsException.isNull(supplierId, BaseErrorCode.PARAM, "供应商ID不能为空");
        PaymentEnum.PayType payType = req.getPayType();
        boolean tripartite = PaymentEnum.PayType.WX == payType || PaymentEnum.PayType.ALIPAY == payType
                || PaymentEnum.PayType.WX_WEB == payType;
        ThrowsException.isTrue(PaymentEnum.PayType.MARKETING != payType && !tripartite, BaseErrorCode.PARAM,
                "不支持的支付方式, 余额支付请使用营销金");

        VirtualPackageFacadeVO servicePackage = loadServicePackage(req.getPackageId());
        validateLevel(servicePackage.getLevelId());
        validateCurrentLevel(supplierId, servicePackage.getLevelId());
        checkPackagePurchaseLimit(supplierId, servicePackage);
        int validityHours = totalValidityHours(servicePackage);
        Money packagePrice = servicePackage.getPackagePrice();
        String purchaseNo = String.valueOf(SnowflakeGenerator.getSnowflakeId());
        String buyerNickname = SecurityUtils.getUsername();
        if (Money.isNull(packagePrice) || !packagePrice.greaterThanZero()) {
            activate(supplierId, servicePackage, validityHours, null);
            recordPackagePurchaseSuccess(supplierId, servicePackage, purchaseNo, buyerNickname);
            return null;
        }

        OrderPayReq orderPayReq = buildOrderPayReq(supplierId, servicePackage, payType, purchaseNo, buyerNickname);
        if (PaymentEnum.PayType.MARKETING == payType) {
            String tradeNo = paymentDomain.saveOrderPayRecord(orderPayReq, null);
            boolean paid = deductMarketing(supplierId, servicePackage, tradeNo);
            ThrowsException.isFalse(paid, BaseErrorCode.PARAM, "营销金余额不足");
            activate(supplierId, servicePackage, validityHours, tradeNo);
            recordPackagePurchaseSuccess(supplierId, servicePackage, purchaseNo, buyerNickname);
            if (!paymentDomain.alterPayState(tradeNo, null)) {
                throw new PlatformException(BaseErrorCode.SERVER, "支付单状态更新失败");
            }
            return null;
        }
        // 三方支付下单预占: 与支付单同事务写入, 支付窗口内同样占用限购
        packagePurchaseRecordDomain.reserve(buildPurchaseRecordReq(supplierId, servicePackage, purchaseNo,
                buyerNickname));
        return orderPayReq;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void activateFromPay(TradeOrderInfoRes tradeOrder) {
        ServicePackageOrderInfo orderInfo = JSONUtil.toBean(tradeOrder.getOrderInfo(),
                ServicePackageOrderInfo.class);
        try {
            if (orderInfo == null || orderInfo.getPackageId() == null) {
                log.error("服务套餐支付回调缺少套餐定位信息, 需人工处理 tradeNo={} orderInfo={}",
                        tradeOrder.getTradeNo(), tradeOrder.getOrderInfo());
                return;
            }
            VirtualPackageFacadeVO servicePackage = virtualPackageApi.getPackage(orderInfo.getPackageId());
            if (servicePackage == null || PackageEnum.Type.SERVICE != servicePackage.getPackageType()) {
                log.error("服务套餐支付回调套餐不存在或类型不符, 需人工处理 tradeNo={} packageId={}",
                        tradeOrder.getTradeNo(), orderInfo.getPackageId());
                return;
            }
            int validityHours = totalValidityHours(servicePackage);
            AccountEntitlementActivateRpcReq activateReq = buildActivateReq(tradeOrder.getAccountId(),
                    servicePackage, validityHours, tradeOrder.getTradeNo());
            activateReq.setClient(orderInfo.getClient() == null ? CLIENT : orderInfo.getClient());
            activateReq.setPlanType(orderInfo.getPlanType() == null ? PLAN_TYPE : orderInfo.getPlanType());
            accountEntitlementApi.activate(activateReq);
            if (StrUtil.isNotBlank(orderInfo.getPurchaseNo())) {
                packagePurchaseRecordDomain.confirmSuccess(orderInfo.getPurchaseNo());
            }
        } catch (BusinessException e) {
            // 支付已成功; 权益激活失败(如当前等级已变化)不抛出, 由人工退款或核查处理
            log.error("服务套餐支付回调激活失败, 需人工处理 tradeNo={} orderInfo={}",
                    tradeOrder.getTradeNo(), tradeOrder.getOrderInfo(), e);
            if (StrUtil.isNotBlank(orderInfo.getPurchaseNo())) {
                packagePurchaseRecordDomain.close(orderInfo.getPurchaseNo());
            }
        }
    }

    /**
     * 校验服务套餐可售
     *
     * @param packageId 套餐ID
     * @return 套餐快照
     */
    private VirtualPackageFacadeVO loadServicePackage(Long packageId) {
        VirtualPackageFacadeVO servicePackage = virtualPackageApi.getPackage(packageId);
        ThrowsException.isNull(servicePackage, PackageErrorCode.PACKAGE_NOT_FOUND, "套餐不存在");
        ThrowsException.isTrue(PackageEnum.Type.SERVICE != servicePackage.getPackageType(),
                BaseErrorCode.PARAM, "所选套餐不是服务套餐");
        boolean onSale = CommonEnum.YesOrNo.YES == servicePackage.getState();
        boolean scopeAllowed = servicePackage.getSaleScope() != null
                && servicePackage.getSaleScope().contains(IDENTITY);
        ThrowsException.isFalse(onSale && scopeAllowed, PackageErrorCode.PACKAGE_NOT_SALE);
        ThrowsException.isTrue(servicePackage.getLevelId() == null, BaseErrorCode.PARAM, "服务套餐未关联权益等级");
        return servicePackage;
    }

    /**
     * 校验目标等级存在、启用且属于供应商企业服务
     *
     * @param levelId 等级ID
     */
    private void validateLevel(Long levelId) {
        PrivilegeLevelRpcVO level = accountEntitlementApi.level(levelId);
        ThrowsException.isNull(level, EntitlementErrorCode.ENTITLEMENT_LEVEL_NOT_FOUND, "权益等级不存在");
        ThrowsException.isTrue(level.getEnable() != CommonEnum.YesOrNo.YES,
                EntitlementErrorCode.ENTITLEMENT_LEVEL_DISABLED);
        ThrowsException.isTrue(level.getClient() != CLIENT || level.getPlanType() != PLAN_TYPE,
                EntitlementErrorCode.ENTITLEMENT_LEVEL_MISMATCH);
    }

    /**
     * 校验当前权益与目标套餐等级一致
     *
     * @param supplierId 供应商ID
     * @param levelId    目标等级ID
     */
    private void validateCurrentLevel(Long supplierId, Long levelId) {
        AccountEntitlementRpcVO current = accountEntitlementApi.current(supplierId, CLIENT, PLAN_TYPE);
        ThrowsException.isTrue(current != null && !Objects.equals(current.getLevelId(), levelId),
                EntitlementErrorCode.ENTITLEMENT_LEVEL_CHANGE_UNSUPPORTED);
    }

    /**
     * 按限购维度统计服务套餐已购次数
     *
     * <p>限购只统计套餐购买次数, 与权益有效期和等级无关</p>
     *
     * @param supplierId     供应商ID
     * @param servicePackage 套餐快照
     */
    private void checkPackagePurchaseLimit(Long supplierId, VirtualPackageFacadeVO servicePackage) {
        Integer purchaseLimit = servicePackage.getPurchaseLimit();
        if (purchaseLimit == null) {
            return;
        }
        List<Long> packageIds = PackageEnum.LimitDimension.ACCOUNT_TYPE == servicePackage.getLimitDimension()
                ? virtualPackageApi.listPackageIds(servicePackage.getPackageType())
                : List.of(servicePackage.getId());
        long purchasedCount = packagePurchaseRecordDomain.countPurchased(supplierId, PurseEnum.User.SUPPLIER,
                packageIds);
        ThrowsException.isTrue(purchasedCount >= purchaseLimit, PackageErrorCode.PACKAGE_PURCHASE_LIMIT_EXCEEDED);
    }

    /**
     * 计算本次套餐总有效期
     *
     * @param servicePackage 套餐快照
     * @return 基础 + 赠送有效期小时数
     */
    private int totalValidityHours(VirtualPackageFacadeVO servicePackage) {
        Integer base = servicePackage.getBaseValidityHours();
        ThrowsException.isTrue(base == null || base <= 0, EntitlementErrorCode.ENTITLEMENT_VALIDITY_INVALID);
        Integer gift = servicePackage.getGiftValidityHours();
        int total = base + (gift == null ? 0 : gift);
        ThrowsException.isTrue(total <= 0, EntitlementErrorCode.ENTITLEMENT_VALIDITY_INVALID);
        return total;
    }

    /**
     * 免费与余额购买成功后写入购买成功记录
     *
     * @param supplierId    供应商ID
     * @param servicePackage 套餐快照
     * @param purchaseNo    购买单号
     * @param buyerNickname 购买人昵称快照
     */
    private void recordPackagePurchaseSuccess(Long supplierId, VirtualPackageFacadeVO servicePackage,
                                              String purchaseNo, String buyerNickname) {
        packagePurchaseRecordDomain.recordSuccess(buildPurchaseRecordReq(supplierId, servicePackage, purchaseNo,
                buyerNickname));
    }

    /**
     * 组装购买记录请求
     *
     * @param supplierId    供应商ID
     * @param servicePackage 套餐快照
     * @param purchaseNo    购买单号
     * @param buyerNickname 购买人昵称快照
     * @return 购买记录请求
     */
    private PackagePurchaseRecordReq buildPurchaseRecordReq(Long supplierId, VirtualPackageFacadeVO servicePackage,
                                                            String purchaseNo, String buyerNickname) {
        PackagePurchaseRecordReq recordReq = new PackagePurchaseRecordReq();
        recordReq.setPackageId(servicePackage.getId());
        recordReq.setPackageName(servicePackage.getPackageName());
        recordReq.setPackageType(PackageEnum.Type.SERVICE);
        recordReq.setAccountId(supplierId);
        recordReq.setAccountType(PurseEnum.User.SUPPLIER);
        recordReq.setNickname(buyerNickname);
        recordReq.setPurchasePrice(servicePackage.getPackagePrice());
        recordReq.setPurchaseNo(purchaseNo);
        return recordReq;
    }

    /**
     * 激活权益
     *
     * @param supplierId     供应商ID
     * @param servicePackage 套餐快照
     * @param validityHours  本次有效期小时数
     * @param orderNo        支付单号, 免费套餐为空
     */
    private void activate(Long supplierId, VirtualPackageFacadeVO servicePackage, int validityHours, String orderNo) {
        accountEntitlementApi.activate(buildActivateReq(supplierId, servicePackage, validityHours, orderNo));
    }

    /**
     * 组装权益激活命令
     *
     * @param supplierId     供应商ID
     * @param servicePackage 套餐快照
     * @param validityHours  本次有效期小时数
     * @param orderNo        支付单号
     * @return 激活命令
     */
    private AccountEntitlementActivateRpcReq buildActivateReq(Long supplierId, VirtualPackageFacadeVO servicePackage,
                                                              int validityHours, String orderNo) {
        AccountEntitlementActivateRpcReq req = new AccountEntitlementActivateRpcReq();
        req.setAccountId(supplierId);
        req.setClient(CLIENT);
        req.setPlanType(PLAN_TYPE);
        req.setEntitlementName(servicePackage.getPackageName());
        req.setLevelId(servicePackage.getLevelId());
        req.setPackageId(servicePackage.getId());
        req.setValidityHours(validityHours);
        req.setOrderNo(orderNo);
        return req;
    }

    /**
     * 扣营销金, 余额不足返回 false
     *
     * @param supplierId     供应商ID
     * @param servicePackage 套餐快照
     * @param tradeNo        支付单号
     * @return 扣款成功返回 true
     */
    private boolean deductMarketing(Long supplierId, VirtualPackageFacadeVO servicePackage, String tradeNo) {
        Money price = servicePackage.getPackagePrice();
        try {
            AccountPurseAlterRecordReq record = new AccountPurseAlterRecordReq();
            record.setAccountId(supplierId);
            record.setAccountType(PurseEnum.User.SUPPLIER);
            record.setPurseType(PurseEnum.Type.MARKETING);
            record.setAmount(price);
            record.setAlterType(PurseEnum.AlterType.SERVICE_PACKAGE_BUY);
            record.setJoinRecordId(servicePackage.getId());
            record.setJoinRecordKey(tradeNo);
            record.setRemark("购买服务套餐[" + servicePackage.getPackageName() + "]，扣营销金"
                    + price.getAmount().stripTrailingZeros().toPlainString() + "元");
            accountPurseDomain.subAmount(record);
            return true;
        } catch (PlatformException | BusinessException e) {
            return false;
        }
    }

    /**
     * 组装三方支付入参
     *
     * @param supplierId     供应商ID
     * @param servicePackage 套餐快照
     * @param payType        支付方式
     * @return 支付入参
     */
    private OrderPayReq buildOrderPayReq(Long supplierId, VirtualPackageFacadeVO servicePackage,
                                         PaymentEnum.PayType payType, String purchaseNo, String buyerNickname) {
        ServicePackageOrderInfo orderInfo = new ServicePackageOrderInfo();
        orderInfo.setPackageId(servicePackage.getId());
        orderInfo.setPlanType(PLAN_TYPE);
        orderInfo.setClient(CLIENT);
        orderInfo.setPurchaseNo(purchaseNo);
        orderInfo.setBuyerNickname(buyerNickname);

        Money price = servicePackage.getPackagePrice();
        OrderPayReq req = new OrderPayReq();
        req.setOrderNo(purchaseNo);
        req.setConsumeType(EarningsEnum.ConsumeType.SERVICE_PACKAGE);
        req.setOrderAmount(price);
        req.setPayAmount(price);
        req.setOrderInfo(JSONUtil.toJsonStr(orderInfo));
        req.setGoodsInfo(servicePackage.getPackageName());
        req.setAccountId(supplierId);
        req.setAccountName(SecurityUtils.getUsername());
        req.setPayType(payType);
        req.setIdentity(IDENTITY);
        return req;
    }
}
