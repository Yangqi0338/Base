package com.newzkl.platform.base.biz.finance.application.purse.service.impl;

import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.finance.application.purse.service.GoodsSeatService;
import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.VirtualPackageApi;
import com.newzkl.platform.base.biz.finance.domain.pay.service.PaymentDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.PackagePurchaseRecordDomain;
import com.newzkl.platform.base.biz.finance.model.account.vo.ConfigSupplierVO;
import com.newzkl.platform.base.biz.finance.model.pay.res.GoodsSeatOrderInfo;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.ChannelPurchaseGoodsSeatReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.PackagePurchaseRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.SupplierPurchaseGoodsSeatReq;
import com.newzkl.platform.base.biz.finance.model.purse.vo.TermAmountVO;
import com.newzkl.platform.base.biz.market.facade.model.VirtualPackageFacadeVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
import com.newzkl.platform.base.common.ddd.facade.ChannelConfigVO;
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
 * 商品位应用服务实现
 *
 * <p>合并原 GoodsSeatSupplierServiceImpl / GoodsSeatChannelServiceImpl 编排与
 * GoodsSeatDomainImpl 动账: 内部不再直调 {@code AccountPurseRepository}, 全部动账走
 * {@code AccountPurseDomain} 的 addAmount/subAmount/refundAddAmount (doPurseAmount
 * 金额操作 + 变动记录一体)。「余额不足返回 false」契约由捕获 doPurseAmount 的
 * {@link PlatformException} 兑现; 编排场景余额不足改抛业务可读提示</p>
 *
 * <p><b>商品位单位 (94 裁决)</b>: {@code GOODS_SEAT} 账户复用资金账户的 {@code amount} 列装
 * 「商品位个数」, <b>1 分 = 1 个商品位</b> (即 {@code Money.of(N)} 即 N 个)。
 * 因此: 购买/赠送 N 个 = {@code Money.of(N)}; 提交审核扣、拒绝/终止退各 1 个 =
 * {@code Money.of(1)}。<b>查询出参不直接给前端 Money</b>: 账户查询 {@code AccountPurseVO}
 * 额外下发整型 {@code seatNum} (= 分值, 仅 GOODS_SEAT 有值), 前端直接按 seatNum 展示。</p>
 *
 * @author KC
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GoodsSeatServiceImpl implements GoodsSeatService {

    private final AccountPurseDomain accountPurseDomain;
    private final AccountPurseConfigDomain accountPurseConfigDomain;
    private final PaymentDomain paymentDomain;
    private final VirtualPackageApi virtualPackageApi;
    private final PackagePurchaseRecordDomain packagePurchaseRecordDomain;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderPayReq supplierPurchaseGoodsSeat(SupplierPurchaseGoodsSeatReq req) {
        Long supplierId = req.getSupplierId();
        ThrowsException.isNull(supplierId, BaseErrorCode.PARAM, "供应商ID不能为空");
        Long seatPackageId = req.getSeatPackageId();

        GoodsSeatOrderInfo orderInfo;
        String goodsInfo;
        if (seatPackageId != null && seatPackageId != 0L) {
            // 套餐购买固定 1 份, 不使用 purchaseNum
            VirtualPackageFacadeVO seatPackage = loadSeatPackage(supplierId, PurseEnum.User.SUPPLIER,
                    seatPackageId, AccountEnum.Identity.SUPPLIER);
            orderInfo = buildPackageOrderInfo(seatPackage);
            goodsInfo = seatPackage.getPackageName();
        } else {
            // 自定义套餐: 校验最小量, 单价取供应商配置商品位费用
            Integer purchaseNum = req.getPurchaseNum();
            ThrowsException.isTrue(purchaseNum == null || purchaseNum <= 0, BaseErrorCode.PARAM, "购买数量不大于0");
            ConfigSupplierVO supplierConfig = accountPurseConfigDomain.querySupplierConfig();
            if (supplierConfig == null) {
                log.info("supplierPurchaseGoodsSeat - 未配置SUPPLIER_CONFIG全局配置");
                throw new PlatformException(BaseErrorCode.SERVER);
            }
            Integer purchaseMinimumNum = supplierConfig.getPurchaseMinimumNum();
            ThrowsException.isTrue(purchaseMinimumNum != null && purchaseNum < purchaseMinimumNum, BaseErrorCode.PARAM, "购买数量不能小于最小购买数量" + purchaseMinimumNum);
            orderInfo = buildCustomOrderInfo(Money.of(supplierConfig.getSkuSpaceFee()).multiply(purchaseNum), purchaseNum);
            goodsInfo = "商品席位购买";
        }
        return purchaseGoodsSeat(supplierId, PurseEnum.User.SUPPLIER, PurseEnum.Type.MARKETING,
                PaymentEnum.PayType.MARKETING, "营销金余额不足", goodsInfo, orderInfo, req.getPayType());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderPayReq channelPurchaseGoodsSeat(ChannelPurchaseGoodsSeatReq req) {
        Long channelId = req.getChannelId();
        Long seatPackageId = req.getSeatPackageId();
        AccountEnum.Identity identity = SecurityUtils.getIdentity();
        PurseEnum.User purseUser = PurseEnum.User.getByRole(identity);

        GoodsSeatOrderInfo orderInfo;
        String goodsInfo;
        if (seatPackageId != null && seatPackageId != 0L) {
            // 套餐购买固定 1 份, 不使用 purchaseNum
            ThrowsException.isNull(purseUser, BaseErrorCode.PARAM, "当前身份不支持购买商品位");
            VirtualPackageFacadeVO seatPackage = loadSeatPackage(channelId, purseUser, seatPackageId, identity);
            orderInfo = buildPackageOrderInfo(seatPackage);
            goodsInfo = seatPackage.getPackageName();
        } else {
            // 自定义套餐: 校验最小量, 单价取渠道配置原价
            Integer purchaseNum = req.getPurchaseNum();
            ThrowsException.isTrue(purchaseNum == null || purchaseNum <= 0, BaseErrorCode.PARAM, "购买数量不大于0");
            ChannelConfigVO channelConfig = accountPurseConfigDomain.defaultChannelConfig();
            if (channelConfig == null) {
                log.info("channelPurchaseGoodsSeat - 未配置CHANNEL_CONFIG全局配置");
                throw new PlatformException(BaseErrorCode.SERVER);
            }
            Integer purchaseMinimumNum = channelConfig.getPurchaseMinimumNum();
            Money seatOriginalPrice = channelConfig.getSeatOriginalPrice();
            ThrowsException.isTrue(NumberUtil.compare(purchaseNum, purchaseMinimumNum) < 0, BaseErrorCode.PARAM, "购买数量不能小于最小购买数量" + purchaseMinimumNum);
            orderInfo = buildCustomOrderInfo(seatOriginalPrice.multiply(purchaseNum), purchaseNum);
            goodsInfo = "商品席位购买";
        }
        return purchaseGoodsSeat(channelId, purseUser, PurseEnum.Type.PURCHASE,
                PaymentEnum.PayType.PURCHASE, "采购金余额不足", goodsInfo, orderInfo, req.getPayType());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void platformGiftGoodsSeat(SupplierPurchaseGoodsSeatReq req) {
        ThrowsException.isTrue(req.getSupplierId() == null, BaseErrorCode.PARAM, "供应商ID不能为空");
        // 赠送数量按「商品位个数」入账, 必须为正数: 0 会落无意义流水, 负数会反向扣减席位
        ThrowsException.isTrue(req.getPurchaseNum() == null || req.getPurchaseNum() <= 0, BaseErrorCode.PARAM, "赠送数量必须大于0");
        accountPurseDomain.addAmount(buildRecordReq(req.getSupplierId(), PurseEnum.User.SUPPLIER,
                PurseEnum.Type.GOODS_SEAT, Money.of(req.getPurchaseNum()),
                PurseEnum.AlterType.PLATFORM_GIFT_GOODS_SEAT, req.getJoinRecordKey()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void supplierSubmitSubGoodsSeat(Long supplierId, String spuCode) {
        // 额度不足(命中 0 行)对齐源 SUB_GOODS_SEAT_FAIL 拦截语义, 换成业务可读提示
        try {
            accountPurseDomain.subAmount(buildRecordReq(supplierId, PurseEnum.User.SUPPLIER,
                    PurseEnum.Type.GOODS_SEAT, Money.of(1),
                    PurseEnum.AlterType.SUPPLIER_GOODS_POSITION_SUB, spuCode));
        } catch (PlatformException | BusinessException e) {
            ThrowsException.exception(BaseErrorCode.PARAM, "剩余商品位不足，请充值");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void channelSubGoodsSeat(PurseEnum.User user, Long channelId, Integer num, String joinRecordKey) {
        if (channelId == null || num == null || num <= 0) {
            return;
        }
        // 额度不足(命中 0 行)对齐 supplierSubmitSubGoodsSeat 语义, 换成业务可读提示
        try {
            accountPurseDomain.subAmount(buildRecordReq(channelId, user,
                    PurseEnum.Type.GOODS_SEAT, Money.of(num),
                    PurseEnum.AlterType.GOODS_POSITION_SUB, joinRecordKey));
        } catch (PlatformException | BusinessException e) {
            ThrowsException.exception(BaseErrorCode.PARAM, "剩余商品位不足，请充值");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void channelAddGoodsSeat(PurseEnum.User user, Long channelId, Integer num, String joinRecordKey) {
        if (channelId == null || num == null || num <= 0) {
            return;
        }
        // 与 channelSubGoodsSeat 成对: 扣位用 subAmount, 返位用无痕回滚的 refundAddAmount,
        // 记 GOODS_POSITION_ADD(商品下架返还商品位), 同一 joinRecordKey(铺货行主键) 可对账
        accountPurseDomain.refundAddAmount(buildRecordReq(channelId, user,
                PurseEnum.Type.GOODS_SEAT, Money.of(num),
                PurseEnum.AlterType.GOODS_POSITION_ADD, joinRecordKey));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void goodsAuditFailAddGoodsSeat(Long supplierId, String spuCode) {
        // 审核未通过返还席位 = 退回增加, 与扣减成对无痕 (同 spuCode 关联)
        accountPurseDomain.refundAddAmount(buildRecordReq(supplierId, PurseEnum.User.SUPPLIER,
                PurseEnum.Type.GOODS_SEAT, Money.of(1),
                PurseEnum.AlterType.SUPPLIER_GOODS_POSITION_ADD, spuCode));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean channelPurchaseGoodsSeat(Long channelId, Integer purchaseNum, Money totalFee,
                                            PaymentEnum.PayType payMode, AccountEnum.Identity identity,
                                            String joinRecordKey) {
        PurseEnum.User purseUser = PurseEnum.User.getByRole(identity);

        // 采购金抵扣: 扣渠道商采购金; 余额不足按原契约返回 false
        if (PaymentEnum.PayType.PURCHASE == payMode) {
            try {
                accountPurseDomain.subAmount(buildRecordReq(channelId, purseUser,
                        PurseEnum.Type.PURCHASE, totalFee,
                        PurseEnum.AlterType.GOODS_POSITION_BUY, joinRecordKey));
            } catch (PlatformException | BusinessException e) {
                return false;
            }
        }

        // 增加商品位额度 (三方支付已扣款, 只加额度)
        accountPurseDomain.addAmount(buildRecordReq(channelId, purseUser,
                PurseEnum.Type.GOODS_SEAT, Money.of(purchaseNum),
                PurseEnum.AlterType.GOODS_POSITION_BUY, joinRecordKey));
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addSeatPackageQuota(Long accountId, AccountEnum.Identity identity, GoodsSeatOrderInfo orderInfo,
                                    String joinRecordKey) {
        PurseEnum.User purseUser = PurseEnum.User.getByRole(identity);
        ThrowsException.isNull(purseUser, BaseErrorCode.PARAM, "当前身份不支持商品位入账");
        addPackageQuota(accountId, purseUser, orderInfo.getPackageId(), orderInfo.getSeatPackageName(),
                orderInfo.getBaseQuota(), orderInfo.getGiftQuota(), orderInfo.getBaseValidityHours(),
                orderInfo.getGiftValidityHours(), orderInfo.getValidityHours(), joinRecordKey);
    }

    /**
     * 校验套餐可售与限购
     *
     * @param accountId  账号ID
     * @param purseUser  钱包客户类型
     * @param packageId  套餐ID
     * @param identity   当前身份
     * @return 套餐快照
     */
    private VirtualPackageFacadeVO loadSeatPackage(Long accountId, PurseEnum.User purseUser, Long packageId,
                                                   AccountEnum.Identity identity) {
        VirtualPackageFacadeVO seatPackage = virtualPackageApi.getPackage(packageId);
        ThrowsException.isNull(seatPackage, PackageErrorCode.PACKAGE_NOT_FOUND, "套餐不存在");
        ThrowsException.isTrue(PackageEnum.Type.SEAT != seatPackage.getPackageType(), BaseErrorCode.PARAM,
                "所选套餐不是商品席位套餐");
        boolean onSale = CommonEnum.YesOrNo.YES == seatPackage.getState();
        boolean scopeAllowed = seatPackage.getSaleScope() != null && seatPackage.getSaleScope().contains(identity);
        ThrowsException.isFalse(onSale && scopeAllowed, PackageErrorCode.PACKAGE_NOT_SALE);
        checkPackagePurchaseLimit(accountId, purseUser, seatPackage);
        return seatPackage;
    }

    /**
     * 按限购维度统计已购次数
     *
     * @param accountId  账号ID
     * @param purseUser  钱包客户类型
     * @param seatPackage 套餐快照
     */
    private void checkPackagePurchaseLimit(Long accountId, PurseEnum.User purseUser,
                                           VirtualPackageFacadeVO seatPackage) {
        Integer purchaseLimit = seatPackage.getPurchaseLimit();
        if (purchaseLimit == null) {
            return;
        }
        List<Long> packageIds = PackageEnum.LimitDimension.ACCOUNT_TYPE == seatPackage.getLimitDimension()
                ? virtualPackageApi.listPackageIds(seatPackage.getPackageType())
                : List.of(seatPackage.getId());
        long purchasedCount = packagePurchaseRecordDomain.countPurchased(accountId, purseUser, packageIds);
        ThrowsException.isTrue(purchasedCount >= purchaseLimit, PackageErrorCode.PACKAGE_PURCHASE_LIMIT_EXCEEDED);
    }

    /**
     * 商品位购买主流程: 免费套餐直接入账, 余额即时结算, 三方返回支付单
     *
     * <p>套餐与自定义购买只在订单快照上不同; 是否写两条套餐流水由快照中的 packageId 决定</p>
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
    private OrderPayReq purchaseGoodsSeat(Long accountId, PurseEnum.User purseUser, PurseEnum.Type goldPurseType,
                                          PaymentEnum.PayType balancePayType, String insufficientMsg,
                                          String goodsInfo, GoodsSeatOrderInfo orderInfo,
                                          PaymentEnum.PayType payType) {
        boolean tripartite = PaymentEnum.PayType.WX == payType || PaymentEnum.PayType.ALIPAY == payType
                || PaymentEnum.PayType.WX_WEB == payType;
        ThrowsException.isTrue(balancePayType != payType && !tripartite, BaseErrorCode.PARAM,
                "不支持的支付方式, 余额支付请使用" + balancePayType.getValue());

        Money totalFee = orderInfo.getPurchasePrice();
        if (Money.isNull(totalFee) || !totalFee.greaterThanZero()) {
            // 仅免费套餐允许跳过支付; 自定义数量购买仍须实付大于 0
            ThrowsException.isTrue(orderInfo.getPackageId() == null || orderInfo.getPackageId() == 0L,
                    BaseErrorCode.PARAM, "实付金额不大于0");
            // 免费套餐无支付单, 用购买单号作为额度流水与限购计数键
            addPackageQuota(accountId, purseUser, orderInfo.getPackageId(), orderInfo.getSeatPackageName(),
                    orderInfo.getBaseQuota(), orderInfo.getGiftQuota(), orderInfo.getBaseValidityHours(),
                    orderInfo.getGiftValidityHours(), orderInfo.getValidityHours(), orderInfo.getPurchaseNo());
            recordPackagePurchaseSuccess(accountId, purseUser, orderInfo);
            return null;
        }

        // 席位购买无优惠: 订单金额即实付金额
        OrderPayReq orderPayReq = buildOrderPayReq(accountId, totalFee, totalFee, JSONUtil.toJsonStr(orderInfo),
                goodsInfo, payType, EarningsEnum.ConsumeType.GOODS_SEAT, orderInfo.getPurchaseNo());
        if (balancePayType == payType) {
            // 余额即时结算: 先落支付单拿 tradeNo 作关联键, 再扣余额 + 加额度
            String tradeNo = paymentDomain.saveOrderPayRecord(orderPayReq, null);
            boolean paid = orderInfo.getPackageId() != null && orderInfo.getPackageId() != 0L
                    ? deductGoldAndAddPackage(accountId, purseUser, goldPurseType, totalFee, orderInfo, tradeNo)
                    : deductGoldAndAddSeat(accountId, purseUser, goldPurseType, totalFee,
                            orderInfo.getPurchaseNum(), tradeNo);
            ThrowsException.isFalse(paid, BaseErrorCode.PARAM, insufficientMsg);
            recordPackagePurchaseSuccess(accountId, purseUser, orderInfo);
            // 余额即时支付无三方回调: 支付单直接置成功, 避免残留「待支付」单
            if (!paymentDomain.alterPayState(tradeNo, null)) {
                throw new PlatformException(BaseErrorCode.SERVER, "支付单状态更新失败");
            }
            return null;
        }
        // 三方支付下单预占: 与支付单同事务写入, 支付窗口内同样占用限购
        if (isPackagePurchase(orderInfo)) {
            packagePurchaseRecordDomain.reserve(buildPurchaseRecordReq(accountId, purseUser, orderInfo));
        }
        return orderPayReq;
    }

    /**
     * 判断是否套餐购买
     *
     * @param orderInfo 订单快照
     * @return 套餐购买返回 true
     */
    private boolean isPackagePurchase(GoodsSeatOrderInfo orderInfo) {
        return orderInfo.getPackageId() != null && orderInfo.getPackageId() != 0L;
    }

    /**
     * 免费与余额购买成功后写入购买成功记录
     *
     * @param accountId 账号ID
     * @param purseUser 钱包客户类型
     * @param orderInfo 订单快照
     */
    private void recordPackagePurchaseSuccess(Long accountId, PurseEnum.User purseUser,
                                              GoodsSeatOrderInfo orderInfo) {
        if (!isPackagePurchase(orderInfo)) {
            return;
        }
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
                                                            GoodsSeatOrderInfo orderInfo) {
        PackagePurchaseRecordReq recordReq = new PackagePurchaseRecordReq();
        recordReq.setPackageId(orderInfo.getPackageId());
        recordReq.setPackageName(orderInfo.getSeatPackageName());
        recordReq.setPackageType(PackageEnum.Type.SEAT);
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
     * @param seatPackage 套餐快照
     * @return 订单快照
     */
    private GoodsSeatOrderInfo buildPackageOrderInfo(VirtualPackageFacadeVO seatPackage) {
        long baseQuota = seatPackage.getBaseQuota() == null ? 0L : seatPackage.getBaseQuota();
        long giftQuota = seatPackage.getGiftQuota() == null ? 0L : seatPackage.getGiftQuota();
        GoodsSeatOrderInfo orderInfo = new GoodsSeatOrderInfo();
        orderInfo.setSeatPackageName(seatPackage.getPackageName());
        orderInfo.setPurchasePrice(seatPackage.getPackagePrice());
        // 购买数量仅作快照展示; 套餐回调按 packageId 分流, 不依赖该字段
        long totalQuota = baseQuota + giftQuota;
        orderInfo.setPurchaseNum(totalQuota <= Integer.MAX_VALUE ? (int) totalQuota : null);
        orderInfo.setPackageId(seatPackage.getId());
        orderInfo.setBaseQuota(baseQuota);
        orderInfo.setGiftQuota(giftQuota);
        orderInfo.setBaseValidityHours(seatPackage.getBaseValidityHours());
        orderInfo.setGiftValidityHours(seatPackage.getGiftValidityHours());
        // 购买单号随订单快照与支付单号下发, 回调按此确认购买记录
        orderInfo.setPurchaseNo(String.valueOf(SnowflakeGenerator.getSnowflakeId()));
        orderInfo.setBuyerNickname(SecurityUtils.getUsername());
        return orderInfo;
    }

    /**
     * 自定义数量购买转订单快照
     *
     * @param purchasePrice 总价
     * @param purchaseNum   购买数量
     * @return 订单快照
     */
    private GoodsSeatOrderInfo buildCustomOrderInfo(Money purchasePrice, Integer purchaseNum) {
        GoodsSeatOrderInfo orderInfo = new GoodsSeatOrderInfo();
        orderInfo.setSeatPackageName("自定义套餐");
        orderInfo.setPurchasePrice(purchasePrice);
        orderInfo.setPurchaseNum(purchaseNum);
        return orderInfo;
    }

    /**
     * 扣余额 + 套餐额度入账, 余额不足返回 false
     *
     * @param accountId     账号ID
     * @param purseUser     钱包客户类型
     * @param goldPurseType 余额科目
     * @param totalFee      套餐价格
     * @param orderInfo     套餐订单快照
     * @param joinRecordKey 关联支付单号
     * @return 扣款成功返回 true
     */
    private boolean deductGoldAndAddPackage(Long accountId, PurseEnum.User purseUser, PurseEnum.Type goldPurseType,
                                            Money totalFee, GoodsSeatOrderInfo orderInfo, String joinRecordKey) {
        try {
            accountPurseDomain.subAmount(buildRecordReq(accountId, purseUser, goldPurseType, totalFee,
                    PurseEnum.AlterType.GOODS_POSITION_BUY, joinRecordKey));
        } catch (PlatformException | BusinessException e) {
            return false;
        }
        addPackageQuota(accountId, purseUser, orderInfo.getPackageId(), orderInfo.getSeatPackageName(),
                orderInfo.getBaseQuota(), orderInfo.getGiftQuota(), orderInfo.getBaseValidityHours(),
                orderInfo.getGiftValidityHours(), orderInfo.getValidityHours(), joinRecordKey);
        return true;
    }

    /**
     * 按正额度写入基础/赠送流水, 同一笔购买共用 joinRecordKey
     *
     * <p>基础与赠送各自按有效期决定入账方式: 有效期非空走限时充值,
     * 为空走普通入账; 赠送额度兼容历史快照的单值有效期</p>
     *
     * @param accountId           账号ID
     * @param purseUser           钱包客户类型
     * @param packageId           套餐ID
     * @param packageName         套餐名称
     * @param baseQuota           基础额度
     * @param giftQuota           赠送额度
     * @param baseValidityHours   基础额度有效期小时数 (null 或 <=0 表示永久)
     * @param giftValidityHours   赠送额度有效期小时数 (null 或 <=0 表示永久)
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
                    base, PurseEnum.AlterType.PACKAGE_BUY, "基础额度", joinRecordKey);
            addQuota(baseReq, base, baseValidityHours, PurseEnum.TermType.BASE);
        }
        if (gift > 0) {
            AccountPurseAlterRecordReq giftReq = buildPackageRecord(accountId, purseUser, packageId, packageName,
                    gift, PurseEnum.AlterType.PACKAGE_GIFT, "赠送额度", joinRecordKey);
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
     * 组装套餐额度流水
     *
     * @param accountId     账号ID
     * @param purseUser     钱包客户类型
     * @param packageId     套餐ID
     * @param packageName   套餐名称
     * @param quota         额度
     * @param alterType     流水类型
     * @param quotaLabel    额度类型文案
     * @param joinRecordKey 关联键
     * @return 动账请求
     */
    private AccountPurseAlterRecordReq buildPackageRecord(Long accountId, PurseEnum.User purseUser, Long packageId,
                                                          String packageName, long quota,
                                                          PurseEnum.AlterType alterType, String quotaLabel,
                                                          String joinRecordKey) {
        AccountPurseAlterRecordReq req = buildRecordReq(accountId, purseUser, PurseEnum.Type.GOODS_SEAT,
                Money.of(quota), alterType, joinRecordKey);
        req.setJoinRecordId(packageId);
        req.setRemark("套餐[" + packageName + "]" + quotaLabel + quota + "个");
        return req;
    }

    /**
     * 扣金科目 + 加商品位额度 (各记一条变动, 带支付单号关联键), 金科目余额不足返回 false
     *
     * @param accountId 账户 id
     * @param accountType 客户类型
     * @param goldPurseType 金科目 (供应商营销金 / 渠道商采购金)
     * @param totalFee 总价
     * @param purchaseNum 商品位数量
     * @param joinRecordKey 关联支付单号
     * @return 扣减成功返回 true
     */
    private boolean deductGoldAndAddSeat(Long accountId, PurseEnum.User accountType, PurseEnum.Type goldPurseType,
                                         Money totalFee, Integer purchaseNum, String joinRecordKey) {
        try {
            accountPurseDomain.subAmount(buildRecordReq(accountId, accountType, goldPurseType, totalFee,
                    PurseEnum.AlterType.GOODS_POSITION_BUY, joinRecordKey));
        } catch (PlatformException | BusinessException e) {
            return false;
        }
        accountPurseDomain.addAmount(buildRecordReq(accountId, accountType, PurseEnum.Type.GOODS_SEAT,
                Money.of(purchaseNum), PurseEnum.AlterType.GOODS_POSITION_BUY, joinRecordKey));
        return true;
    }

    /**
     * 组装 OrderPayReq 公共字段
     */
    private OrderPayReq buildOrderPayReq(Long accountId, Money payAmount, Money goodsAmount,
                                         String orderInfo, String goodsInfo,
                                         PaymentEnum.PayType payType, EarningsEnum.ConsumeType consumeType,
                                         String orderNo) {
        OrderPayReq req = new OrderPayReq();
        req.setOrderNo(StrUtil.isBlank(orderNo)
                ? String.valueOf(SnowflakeGenerator.getSnowflakeId()) : orderNo);
        req.setConsumeType(consumeType);
        req.setOrderAmount(goodsAmount);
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
     * @param accountId 账户 id
     * @param accountType 客户类型
     * @param purseType 账户(钱包)类型
     * @param amount 变动额度
     * @param alterType 变动语义类型
     * @param joinRecordKey 关联支付单号等业务键
     * @return 变动记录请求
     */
    private AccountPurseAlterRecordReq buildRecordReq(Long accountId, PurseEnum.User accountType,
                                                      PurseEnum.Type purseType, Money amount,
                                                      PurseEnum.AlterType alterType,
                                                      String joinRecordKey) {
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
