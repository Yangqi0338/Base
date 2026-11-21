package com.newzkl.platform.base.biz.finance.application.purse.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.finance.application.purse.service.BlockchainPackageService;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.VirtualPackageApi;
import com.newzkl.platform.base.biz.finance.domain.pay.service.PaymentDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.PackagePurchaseRecordDomain;
import com.newzkl.platform.base.biz.finance.model.pay.res.BlockchainPackageOrderInfo;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.AddAccountPurseReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.BlockchainPackagePurchaseReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.PackagePurchaseRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO;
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
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 区块链套餐应用服务实现
 *
 * <p>结构对齐 {@code GoodsSeatServiceImpl} 席位套餐购买, 科目换 {@code BLOCK_CHAIN};
 * 单位口径 1 分槽位 = 1 次, 与 {@code ChainAccountPurseDomain} 扣减侧一致。
 * 赠送次数走限时充值路径入 {@code termAmount} 赠送槽, 本版无有效期 (expire.time=null 表示永久)</p>
 *
 * @author KC
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BlockchainPackageServiceImpl implements BlockchainPackageService {

    private final AccountPurseDomain accountPurseDomain;
    private final PaymentDomain paymentDomain;
    private final VirtualPackageApi virtualPackageApi;
    private final PackagePurchaseRecordDomain packagePurchaseRecordDomain;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderPayReq supplierPurchaseBlockchainPackage(BlockchainPackagePurchaseReq req) {
        Long accountId = req.getAccountId();
        ThrowsException.isNull(accountId, BaseErrorCode.PARAM, "购买账号不能为空");
        VirtualPackageFacadeVO chainPackage = loadBlockchainPackage(accountId, PurseEnum.User.SUPPLIER,
                req.getPackageId(), AccountEnum.Identity.SUPPLIER);
        BlockchainPackageOrderInfo orderInfo = buildPackageOrderInfo(chainPackage);
        return purchaseBlockchainPackage(accountId, PurseEnum.User.SUPPLIER, PurseEnum.Type.MARKETING,
                PaymentEnum.PayType.MARKETING, "营销金余额不足", chainPackage.getPackageName(),
                orderInfo, req.getPayType());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderPayReq channelPurchaseBlockchainPackage(BlockchainPackagePurchaseReq req) {
        Long accountId = req.getAccountId();
        ThrowsException.isNull(accountId, BaseErrorCode.PARAM, "购买账号不能为空");
        AccountEnum.Identity identity = SecurityUtils.getIdentity();
        PurseEnum.User purseUser = PurseEnum.User.getByRole(identity);
        ThrowsException.isNull(purseUser, BaseErrorCode.PARAM, "当前身份不支持购买上链次数套餐");
        VirtualPackageFacadeVO chainPackage = loadBlockchainPackage(accountId, purseUser,
                req.getPackageId(), identity);
        BlockchainPackageOrderInfo orderInfo = buildPackageOrderInfo(chainPackage);
        return purchaseBlockchainPackage(accountId, purseUser, PurseEnum.Type.PURCHASE,
                PaymentEnum.PayType.PURCHASE, "采购金余额不足", chainPackage.getPackageName(),
                orderInfo, req.getPayType());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addBlockchainPackageQuota(Long accountId, AccountEnum.Identity identity,
                                          BlockchainPackageOrderInfo orderInfo, String joinRecordKey) {
        PurseEnum.User purseUser = PurseEnum.User.getByRole(identity);
        ThrowsException.isNull(purseUser, BaseErrorCode.PARAM, "当前身份不支持上链次数入账");
        // 存量渠道商无 BLOCK_CHAIN 科目在户, 入账前兜底补建 (initFinance 只对增量生效)
        ensureBlockchainPurse(accountId, purseUser);
        addPackageQuota(accountId, purseUser, orderInfo.getPackageId(), orderInfo.getPackageName(),
                orderInfo.getBaseQuota(), orderInfo.getGiftQuota(), orderInfo.getBaseValidityHours(),
                orderInfo.getGiftValidityHours(), orderInfo.getValidityHours(), joinRecordKey);
    }

    /**
     * 校验上链次数套餐可售与限购
     *
     * @param accountId 账号ID
     * @param purseUser 钱包客户类型
     * @param packageId 套餐ID
     * @param identity  当前身份
     * @return 套餐快照
     */
    private VirtualPackageFacadeVO loadBlockchainPackage(Long accountId, PurseEnum.User purseUser,
                                                         Long packageId, AccountEnum.Identity identity) {
        VirtualPackageFacadeVO chainPackage = virtualPackageApi.getPackage(packageId);
        ThrowsException.isNull(chainPackage, PackageErrorCode.PACKAGE_NOT_FOUND, "套餐不存在");
        ThrowsException.isTrue(PackageEnum.Type.BLOCKCHAIN != chainPackage.getPackageType(), BaseErrorCode.PARAM,
                "所选套餐不是上链次数套餐");
        boolean onSale = CommonEnum.YesOrNo.YES == chainPackage.getState();
        boolean scopeAllowed = chainPackage.getSaleScope() != null && chainPackage.getSaleScope().contains(identity);
        ThrowsException.isFalse(onSale && scopeAllowed, PackageErrorCode.PACKAGE_NOT_SALE);
        checkPackagePurchaseLimit(accountId, purseUser, chainPackage);
        return chainPackage;
    }

    /**
     * 按限购维度统计已购次数
     *
     * <p>限购口径与席位套餐一致: 按类型维度统计全部上链次数套餐, 按套餐维度只统计自身</p>
     *
     * @param accountId    账号ID
     * @param purseUser    钱包客户类型
     * @param chainPackage 套餐快照
     */
    private void checkPackagePurchaseLimit(Long accountId, PurseEnum.User purseUser,
                                           VirtualPackageFacadeVO chainPackage) {
        Integer purchaseLimit = chainPackage.getPurchaseLimit();
        if (purchaseLimit == null) {
            return;
        }
        List<Long> packageIds = PackageEnum.LimitDimension.ACCOUNT_TYPE == chainPackage.getLimitDimension()
                ? virtualPackageApi.listPackageIds(chainPackage.getPackageType())
                : List.of(chainPackage.getId());
        long purchasedCount = packagePurchaseRecordDomain.countPurchased(accountId, purseUser, packageIds);
        ThrowsException.isTrue(purchasedCount >= purchaseLimit, PackageErrorCode.PACKAGE_PURCHASE_LIMIT_EXCEEDED);
    }

    /**
     * 上链次数套餐购买主流程: 免费套餐直接入账, 余额即时结算, 三方返回支付单
     *
     * <p>余额支付关联键复刻席位购买: 先落支付单拿 tradeNo, 再扣余额 + 双槽位入账 + 支付单置成功,
     * 同一事务无残留待支付单</p>
     *
     * @param accountId       账号ID
     * @param purseUser       钱包客户类型
     * @param goldPurseType   余额科目 (供应商营销金 / 渠道商采购金)
     * @param balancePayType  余额支付方式 (供应商 MARKETING / 渠道商 PURCHASE)
     * @param insufficientMsg 余额不足提示
     * @param goodsInfo       支付商品描述
     * @param orderInfo       订单快照
     * @param payType         支付方式
     * @return 三方支付入参; 余额已结算或免费返回 null
     */
    private OrderPayReq purchaseBlockchainPackage(Long accountId, PurseEnum.User purseUser,
                                                  PurseEnum.Type goldPurseType, PaymentEnum.PayType balancePayType,
                                                  String insufficientMsg, String goodsInfo,
                                                  BlockchainPackageOrderInfo orderInfo,
                                                  PaymentEnum.PayType payType) {
        boolean tripartite = PaymentEnum.PayType.WX == payType || PaymentEnum.PayType.ALIPAY == payType
                || PaymentEnum.PayType.WX_WEB == payType;
        ThrowsException.isTrue(balancePayType != payType && !tripartite, BaseErrorCode.PARAM,
                "不支持的支付方式, 余额支付请使用" + balancePayType.getValue());

        Money totalFee = orderInfo.getPurchasePrice();
        if (Money.isNull(totalFee) || !totalFee.greaterThanZero()) {
            // 免费套餐无支付单, 用购买单号作关联键与限购计数键
            addPackageQuota(accountId, purseUser, orderInfo.getPackageId(), orderInfo.getPackageName(),
                    orderInfo.getBaseQuota(), orderInfo.getGiftQuota(), orderInfo.getBaseValidityHours(),
                    orderInfo.getGiftValidityHours(), orderInfo.getValidityHours(), orderInfo.getPurchaseNo());
            recordPackagePurchaseSuccess(accountId, purseUser, orderInfo);
            return null;
        }

        OrderPayReq orderPayReq = buildOrderPayReq(accountId, totalFee, JSONUtil.toJsonStr(orderInfo),
                goodsInfo, payType, orderInfo.getPurchaseNo());
        if (balancePayType == payType) {
            // 余额即时结算: 先落支付单拿 tradeNo 作关联键, 再扣余额 + 加额度
            String tradeNo = paymentDomain.saveOrderPayRecord(orderPayReq, null);
            boolean paid = deductGoldAndAddQuota(accountId, purseUser, goldPurseType, totalFee, orderInfo, tradeNo);
            ThrowsException.isFalse(paid, BaseErrorCode.PARAM, insufficientMsg);
            recordPackagePurchaseSuccess(accountId, purseUser, orderInfo);
            // 余额即时支付无三方回调: 支付单直接置成功, 避免残留「待支付」单
            if (!paymentDomain.alterPayState(tradeNo, null)) {
                throw new PlatformException(BaseErrorCode.SERVER, "支付单状态更新失败");
            }
            return null;
        }
        // 三方支付下单预占: 与支付单同事务写入, 支付窗口内同样占用限购
        packagePurchaseRecordDomain.reserve(buildPurchaseRecordReq(accountId, purseUser, orderInfo));
        return orderPayReq;
    }

    /**
     * 免费与余额购买成功后写入购买成功记录
     *
     * @param accountId 账号ID
     * @param purseUser 钱包客户类型
     * @param orderInfo 订单快照
     */
    private void recordPackagePurchaseSuccess(Long accountId, PurseEnum.User purseUser,
                                              BlockchainPackageOrderInfo orderInfo) {
        packagePurchaseRecordDomain.recordSuccess(buildPurchaseRecordReq(accountId, purseUser, orderInfo));
    }

    /**
     * 组装购买记录请求
     *
     * @param accountId 账号ID
     * @param purseUser 钱包客户类型
     * @param orderInfo 订单快照
     * @return 购买记录请求
     */
    private PackagePurchaseRecordReq buildPurchaseRecordReq(Long accountId, PurseEnum.User purseUser,
                                                            BlockchainPackageOrderInfo orderInfo) {
        PackagePurchaseRecordReq recordReq = new PackagePurchaseRecordReq();
        recordReq.setPackageId(orderInfo.getPackageId());
        recordReq.setPackageName(orderInfo.getPackageName());
        recordReq.setPackageType(PackageEnum.Type.BLOCKCHAIN);
        recordReq.setAccountId(accountId);
        recordReq.setAccountType(purseUser);
        recordReq.setNickname(orderInfo.getBuyerNickname());
        recordReq.setPurchasePrice(orderInfo.getPurchasePrice());
        recordReq.setPurchaseNo(orderInfo.getPurchaseNo());
        return recordReq;
    }

    /**
     * 套餐快照转订单快照
     *
     * @param chainPackage 套餐快照
     * @return 订单快照
     */
    private BlockchainPackageOrderInfo buildPackageOrderInfo(VirtualPackageFacadeVO chainPackage) {
        BlockchainPackageOrderInfo orderInfo = new BlockchainPackageOrderInfo();
        orderInfo.setPackageName(chainPackage.getPackageName());
        orderInfo.setPurchasePrice(chainPackage.getPackagePrice());
        orderInfo.setPackageId(chainPackage.getId());
        orderInfo.setBaseQuota(chainPackage.getBaseQuota());
        orderInfo.setGiftQuota(chainPackage.getGiftQuota());
        orderInfo.setBaseValidityHours(chainPackage.getBaseValidityHours());
        orderInfo.setGiftValidityHours(chainPackage.getGiftValidityHours());
        // 购买单号随订单快照与支付单号下发, 回调按此确认购买记录
        orderInfo.setPurchaseNo(String.valueOf(SnowflakeGenerator.getSnowflakeId()));
        orderInfo.setBuyerNickname(SecurityUtils.getUsername());
        return orderInfo;
    }

    /**
     * 扣余额 + 上链次数双槽位入账, 余额不足返回 false
     *
     * <p>扣款流水类型 {@code BLOCKCHAIN_PACKAGE_BUY}, 与赠送入账共用支付单号关联键</p>
     *
     * @param accountId     账号ID
     * @param purseUser     钱包客户类型
     * @param goldPurseType 余额科目
     * @param totalFee      套餐价格
     * @param orderInfo     套餐订单快照
     * @param joinRecordKey 关联支付单号
     * @return 扣款成功返回 true
     */
    private boolean deductGoldAndAddQuota(Long accountId, PurseEnum.User purseUser, PurseEnum.Type goldPurseType,
                                          Money totalFee, BlockchainPackageOrderInfo orderInfo,
                                          String joinRecordKey) {
        try {
            accountPurseDomain.subAmount(buildRecordReq(accountId, purseUser, goldPurseType, totalFee,
                    PurseEnum.AlterType.BLOCKCHAIN_PACKAGE_BUY, joinRecordKey));
        } catch (PlatformException | BusinessException e) {
            return false;
        }
        addPackageQuota(accountId, purseUser, orderInfo.getPackageId(), orderInfo.getPackageName(),
                orderInfo.getBaseQuota(), orderInfo.getGiftQuota(), orderInfo.getBaseValidityHours(),
                orderInfo.getGiftValidityHours(), orderInfo.getValidityHours(), joinRecordKey);
        return true;
    }

    /**
     * 按正额度写入基础/赠送流水, 同一笔购买共用 joinRecordKey
     *
     * <p>基础与赠送各自按有效期决定入账方式: 有效期非空走限时充值,
     * 为空走普通入账; 赠送次数兼容历史快照的单值有效期</p>
     *
     * @param accountId           账号ID
     * @param purseUser           钱包客户类型
     * @param packageId           套餐ID
     * @param packageName         套餐名称
     * @param baseQuota           基础次数
     * @param giftQuota           赠送次数
     * @param baseValidityHours   基础次数有效期小时数 (null 或 <=0 表示永久)
     * @param giftValidityHours   赠送次数有效期小时数 (null 或 <=0 表示永久)
     * @param legacyValidityHours 历史快照赠送有效期小时数 (仅赠送兜底)
     * @param joinRecordKey       关联键 (支付单号 / 免费购买请求号)
     */
    private void addPackageQuota(Long accountId, PurseEnum.User purseUser, Long packageId, String packageName,
                                 Long baseQuota, Long giftQuota, Integer baseValidityHours,
                                 Integer giftValidityHours, Integer legacyValidityHours, String joinRecordKey) {
        long base = baseQuota == null ? 0L : baseQuota;
        long gift = giftQuota == null ? 0L : giftQuota;
        if (base > 0) {
            AccountPurseAlterRecordReq baseReq = buildPackageRecord(accountId, purseUser, packageId, packageName,
                    base, PurseEnum.AlterType.PACKAGE_BUY, "基础次数", joinRecordKey);
            addQuota(baseReq, base, baseValidityHours, PurseEnum.TermType.BASE);
        }
        if (gift > 0) {
            AccountPurseAlterRecordReq giftReq = buildPackageRecord(accountId, purseUser, packageId, packageName,
                    gift, PurseEnum.AlterType.PACKAGE_GIFT, "赠送次数", joinRecordKey);
            Integer effectiveValidity = giftValidityHours != null ? giftValidityHours : legacyValidityHours;
            addQuota(giftReq, gift, effectiveValidity, PurseEnum.TermType.GIFT);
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
     * 组装上链次数套餐额度流水
     *
     * @param accountId     账号ID
     * @param purseUser     钱包客户类型
     * @param packageId     套餐ID
     * @param packageName   套餐名称
     * @param quota         次数
     * @param alterType     流水类型
     * @param quotaLabel    次数类型文案
     * @param joinRecordKey 关联键
     * @return 动账请求
     */
    private AccountPurseAlterRecordReq buildPackageRecord(Long accountId, PurseEnum.User purseUser, Long packageId,
                                                          String packageName, long quota,
                                                          PurseEnum.AlterType alterType, String quotaLabel,
                                                          String joinRecordKey) {
        AccountPurseAlterRecordReq req = buildRecordReq(accountId, purseUser, PurseEnum.Type.BLOCK_CHAIN,
                Money.of(quota), alterType, joinRecordKey);
        req.setJoinRecordId(packageId);
        req.setRemark("套餐[" + packageName + "]" + quotaLabel + quota + "次");
        return req;
    }

    /**
     * 链账户科目兜底补建
     *
     * <p>存量渠道商建户时未包含 {@code BLOCK_CHAIN} 科目, 三方回调入账在独立事务无法依赖
     * 购买链路的建户, 查无即补建零余额科目</p>
     *
     * @param accountId 账号ID
     * @param purseUser 钱包客户类型
     */
    private void ensureBlockchainPurse(Long accountId, PurseEnum.User purseUser) {
        AccountPurseQuery query = new AccountPurseQuery();
        query.setAccountId(accountId);
        query.setAccountType(purseUser);
        query.setPurseType(PurseEnum.Type.BLOCK_CHAIN);
        if (CollUtil.isEmpty(accountPurseDomain.queryAccountPurse(query))) {
            log.info("链账户科目不在户, 兜底补建, accountId : {}, accountType : {}", accountId, purseUser);
            AddAccountPurseReq addReq = new AddAccountPurseReq();
            addReq.setAccountId(accountId);
            addReq.setAccountType(purseUser);
            addReq.setPurseType(PurseEnum.Type.BLOCK_CHAIN);
            accountPurseDomain.addAccountPurse(List.of(addReq));
        }
    }

    /**
     * 组装 OrderPayReq 公共字段
     *
     * @param accountId  账号ID
     * @param payAmount  实付金额 (套餐无优惠, 订单金额一致)
     * @param orderInfo  订单快照 JSON
     * @param goodsInfo  支付商品描述
     * @param payType    支付方式
     * @return 三方支付入参
     */
    private OrderPayReq buildOrderPayReq(Long accountId, Money payAmount, String orderInfo, String goodsInfo,
                                         PaymentEnum.PayType payType, String orderNo) {
        OrderPayReq req = new OrderPayReq();
        req.setOrderNo(StrUtil.isBlank(orderNo)
                ? String.valueOf(SnowflakeGenerator.getSnowflakeId()) : orderNo);
        req.setConsumeType(EarningsEnum.ConsumeType.BLOCK_CHAIN_PACKAGE);
        req.setOrderAmount(payAmount);
        req.setPayAmount(payAmount);
        req.setOrderInfo(orderInfo);
        req.setGoodsInfo(goodsInfo);
        req.setAccountId(accountId);
        req.setAccountName(SecurityUtils.getUsername());
        req.setPayType(payType);
        // 下单身份落支付单: 三方回调按身份定钱包类型, 缺失回调动账会拒执
        req.setIdentity(SecurityUtils.getIdentity());
        return req;
    }

    /**
     * 组装账户变动记录请求 (动账 + 记录一体, 即 doPurseAmount 入参)
     *
     * @param accountId     账号ID
     * @param accountType   客户类型
     * @param purseType     账户(钱包)类型
     * @param amount        变动额度
     * @param alterType     变动语义类型
     * @param joinRecordKey 关联支付单号等业务键
     * @return 变动记录请求
     */
    private AccountPurseAlterRecordReq buildRecordReq(Long accountId, PurseEnum.User accountType,
                                                      PurseEnum.Type purseType, Money amount,
                                                      PurseEnum.AlterType alterType, String joinRecordKey) {
        AccountPurseAlterRecordReq req = new AccountPurseAlterRecordReq();
        req.setAccountId(accountId);
        req.setAccountType(accountType);
        req.setPurseType(purseType);
        req.setAmount(amount);
        req.setAlterType(alterType);
        req.setJoinRecordKey(joinRecordKey);
        return req;
    }
}
