package com.newzkl.platform.base.biz.finance.application.purse.service.impl;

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
import com.newzkl.platform.base.biz.market.facade.model.VirtualPackageFacadeVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.ChannelConfigVO;
import com.newzkl.platform.base.common.ddd.facade.OrderPayReq;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.constant.PackageErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.PackageEnum;
import cn.hutool.json.JSONUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code GoodsSeatServiceImpl} 席位购买/赠送写链路测试
 *
 * <p>纯 JUnit 5 + Mockito, 不启动 Spring 容器、不连 DB。锁定四处修复:
 * ① 供应商营销金购买只扣一次营销金、只加一次席位 (不再追加 PURCHASE 扣款/加位);
 * ② 余额支付分支返回 null 交 CashPayService 回余额结果, 支付单直接置成功;
 * ③ 订单金额 orderAmount 与实付 payAmount 一致 (不再按 purchasePrice × purchaseNum 翻倍);
 * ④ 平台赠送做数量/主体校验;
 * ⑤ 商品位单位 1 分 = 1 个 (购买/赠送/扣位/退位金额均按 1 分/个, 即 Money.of(num));
 * ⑥ 渠道商商品位返还与扣减成对 (下架返位记 GOODS_POSITION_ADD, 非正数量忽略)。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("商品位应用服务")
class GoodsSeatServiceImplTest {

    private static final Long ACCOUNT_ID = 90001L;

    @Mock
    private AccountPurseDomain accountPurseDomain;

    @Mock
    private AccountPurseConfigDomain accountPurseConfigDomain;

    @Mock
    private PaymentDomain paymentDomain;

    @Mock
    private VirtualPackageApi virtualPackageApi;

    @Mock
    private PackagePurchaseRecordDomain packagePurchaseRecordDomain;

    private GoodsSeatServiceImpl goodsSeatService;

    @BeforeEach
    void setUp() {
        goodsSeatService = new GoodsSeatServiceImpl(accountPurseDomain,
                accountPurseConfigDomain, paymentDomain, virtualPackageApi, packagePurchaseRecordDomain);
    }

    /**
     * 自定义数量 + 营销金: 只扣一次 MARKETING、只加一次 GOODS_SEAT, 返回 null, 支付单置成功
     */
    @Test
    @DisplayName("供应商购买席位: 营销金单次扣款+单次加位, 订单金额=实付")
    void supplierPurchaseByMarketingGold() {
        SupplierPurchaseGoodsSeatReq req = supplierReq(PaymentEnum.PayType.MARKETING, 0L, 3);
        when(accountPurseConfigDomain.querySupplierConfig()).thenReturn(supplierConfig(100, 1));
        when(paymentDomain.saveOrderPayRecord(any(), isNull())).thenReturn("T1");
        when(paymentDomain.alterPayState("T1", null)).thenReturn(true);

        OrderPayReq result = goodsSeatService.supplierPurchaseGoodsSeat(req);

        assertNull(result);
        // 订单金额 = 实付 = 100 分 × 3 = 300 分
        OrderPayReq payReq = capturePayReq();
        assertEquals(Money.of(300), payReq.getOrderAmount());
        assertEquals(Money.of(300), payReq.getPayAmount());
        // 营销金扣一次
        AccountPurseAlterRecordReq goldSub = captureSub();
        assertEquals(PurseEnum.Type.MARKETING, goldSub.getPurseType());
        assertEquals(PurseEnum.User.SUPPLIER, goldSub.getAccountType());
        assertEquals(Money.of(300), goldSub.getAmount());
        assertEquals("T1", goldSub.getJoinRecordKey());
        // 席位加一次 (3 个)
        AccountPurseAlterRecordReq seatAdd = captureAdd();
        assertEquals(PurseEnum.Type.GOODS_SEAT, seatAdd.getPurseType());
        assertEquals(Money.of(3), seatAdd.getAmount());
        assertEquals("T1", seatAdd.getJoinRecordKey());
        // 余额即时支付: 支付单直接置成功, 不再走 channelPurchaseGoodsSeat (不出现 PURCHASE 扣款/二次加位)
        verify(paymentDomain).alterPayState("T1", null);
    }

    /**
     * 供应商余额支付方式严格为营销金, 不接受采购金码
     */
    @Test
    @DisplayName("供应商购买席位: 采购金支付方式拒绝")
    void supplierShouldRejectPurchasePayType() {
        SupplierPurchaseGoodsSeatReq req = supplierReq(PaymentEnum.PayType.PURCHASE, 9L, null);
        when(virtualPackageApi.getPackage(9L)).thenReturn(seatPackage(9L, Money.of(100L), 1L, 0L,
                null, null, AccountEnum.Identity.SUPPLIER));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> goodsSeatService.supplierPurchaseGoodsSeat(req));

        assertTrue(exception.equalsCode(BaseErrorCode.PARAM));
        assertTrue(exception.getMessage().contains(PaymentEnum.PayType.MARKETING.getValue()));
        verify(paymentDomain, never()).saveOrderPayRecord(any(), any());
        verify(accountPurseDomain, never()).subAmount(any());
        verify(accountPurseDomain, never()).addAmount(any());
        verify(accountPurseDomain, never()).addAmountWithTerm(any());
    }

    /**
     * 渠道商余额支付方式严格为采购金, 不接受营销金码
     */
    @Test
    @DisplayName("渠道商购买席位: 营销金支付方式拒绝")
    void channelShouldRejectMarketingPayType() {
        ChannelPurchaseGoodsSeatReq req = new ChannelPurchaseGoodsSeatReq();
        req.setChannelId(ACCOUNT_ID);
        req.setPayType(PaymentEnum.PayType.MARKETING);
        req.setSeatPackageId(9L);
        when(virtualPackageApi.getPackage(9L)).thenReturn(seatPackage(9L, Money.of(100L), 1L, 0L,
                null, null, AccountEnum.Identity.CHANNEL));

        try (MockedStatic<SecurityUtils> securityUtils = Mockito.mockStatic(SecurityUtils.class)) {
            securityUtils.when(SecurityUtils::getIdentity).thenReturn(AccountEnum.Identity.CHANNEL);

            BusinessException exception = assertThrows(BusinessException.class,
                    () -> goodsSeatService.channelPurchaseGoodsSeat(req));

            assertTrue(exception.equalsCode(BaseErrorCode.PARAM));
            assertTrue(exception.getMessage().contains("采购金"));
            verify(paymentDomain, never()).saveOrderPayRecord(any(), any());
            verify(accountPurseDomain, never()).subAmount(any());
            verify(accountPurseDomain, never()).addAmount(any());
            verify(accountPurseDomain, never()).addAmountWithTerm(any());
        }
    }

    /**
     * 供应商套餐购买: 价格取套餐价, 基础+赠送额度分别落流水, 共用支付单号
     */
    @Test
    @DisplayName("供应商购买套餐: 营销金扣款 + 基础/赠送双流水")
    void supplierPurchaseByPackage() {
        SupplierPurchaseGoodsSeatReq req = supplierReq(PaymentEnum.PayType.MARKETING, 9L, 99);
        when(virtualPackageApi.getPackage(9L)).thenReturn(seatPackage(9L, Money.of(500L), 5L, 2L,
                null, null, AccountEnum.Identity.SUPPLIER));
        when(paymentDomain.saveOrderPayRecord(any(), isNull())).thenReturn("T2");
        when(paymentDomain.alterPayState("T2", null)).thenReturn(true);

        OrderPayReq result = goodsSeatService.supplierPurchaseGoodsSeat(req);

        assertNull(result);
        OrderPayReq payReq = capturePayReq();
        assertEquals(Money.of(500), payReq.getOrderAmount());
        assertEquals(Money.of(500), payReq.getPayAmount());
        GoodsSeatOrderInfo orderInfo = JSONUtil.toBean(payReq.getOrderInfo(), GoodsSeatOrderInfo.class);
        assertEquals(9L, orderInfo.getPackageId());
        assertEquals(5L, orderInfo.getBaseQuota());
        assertEquals(2L, orderInfo.getGiftQuota());
        assertEquals(7, orderInfo.getPurchaseNum());

        AccountPurseAlterRecordReq goldSub = captureSub();
        assertEquals(PurseEnum.Type.MARKETING, goldSub.getPurseType());
        assertEquals(Money.of(500), goldSub.getAmount());
        assertEquals("T2", goldSub.getJoinRecordKey());

        AccountPurseAlterRecordReq baseRecord = captureAddRecords()[0];
        assertEquals(Money.of(5), baseRecord.getAmount());
        assertEquals(9L, baseRecord.getJoinRecordId());
        assertEquals("T2", baseRecord.getJoinRecordKey());
        assertTrue(baseRecord.getRemark().contains("基础额度"));

        AccountPurseAlterRecordReq giftRecord = captureAddWithTermRecords()[0];
        assertEquals(Money.of(2), giftRecord.getAmount());
        assertEquals(9L, giftRecord.getJoinRecordId());
        assertEquals("T2", giftRecord.getJoinRecordKey());
        assertTrue(giftRecord.getRemark().contains("赠送额度"));
        assertNotNull(giftRecord.getExpire());
        assertEquals(PurseEnum.TermType.GIFT, giftRecord.getExpire().getType());
        assertNull(giftRecord.getExpire().getTime());
        verify(paymentDomain).alterPayState("T2", null);
    }

    /**
     * 渠道商套餐购买: 采购金扣款, 身份取当前登录身份
     */
    @Test
    @DisplayName("渠道商购买套餐: 采购金扣款 + 双流水")
    void channelPurchaseByPackage() {
        ChannelPurchaseGoodsSeatReq req = new ChannelPurchaseGoodsSeatReq();
        req.setChannelId(ACCOUNT_ID);
        req.setPayType(PaymentEnum.PayType.PURCHASE);
        req.setSeatPackageId(9L);
        when(virtualPackageApi.getPackage(9L)).thenReturn(seatPackage(9L, Money.of(300L), 2L, 1L,
                null, null, AccountEnum.Identity.CHANNEL));
        when(paymentDomain.saveOrderPayRecord(any(), isNull())).thenReturn("T3");
        when(paymentDomain.alterPayState("T3", null)).thenReturn(true);

        try (MockedStatic<SecurityUtils> securityUtils = Mockito.mockStatic(SecurityUtils.class)) {
            securityUtils.when(SecurityUtils::getIdentity).thenReturn(AccountEnum.Identity.CHANNEL);

            OrderPayReq result = goodsSeatService.channelPurchaseGoodsSeat(req);

            assertNull(result);
            AccountPurseAlterRecordReq goldSub = captureSub();
            assertEquals(PurseEnum.Type.PURCHASE, goldSub.getPurseType());
            assertEquals(PurseEnum.User.CHANNEL, goldSub.getAccountType());
            assertEquals(Money.of(300), goldSub.getAmount());
            AccountPurseAlterRecordReq baseRecord = captureAddRecords()[0];
            assertEquals(PurseEnum.User.CHANNEL, baseRecord.getAccountType());
            AccountPurseAlterRecordReq giftRecord = captureAddWithTermRecords()[0];
            assertEquals(PurseEnum.User.CHANNEL, giftRecord.getAccountType());
            assertEquals(PurseEnum.TermType.GIFT, giftRecord.getExpire().getType());
            assertNull(giftRecord.getExpire().getTime());
        }
    }

    /**
     * 免费套餐: 不落支付单, 直接入账, 购买请求号非空
     */
    @Test
    @DisplayName("免费套餐: 不落支付单 + 双流水共用购买请求号")
    void freePackageShouldAddQuotaWithoutPayment() {
        SupplierPurchaseGoodsSeatReq req = supplierReq(PaymentEnum.PayType.MARKETING, 9L, null);
        when(virtualPackageApi.getPackage(9L)).thenReturn(seatPackage(9L, Money.ZERO, 3L, 2L,
                null, null, AccountEnum.Identity.SUPPLIER));

        OrderPayReq result = goodsSeatService.supplierPurchaseGoodsSeat(req);

        assertNull(result);
        verify(paymentDomain, never()).saveOrderPayRecord(any(), any());
        verify(paymentDomain, never()).alterPayState(any(), any());
        AccountPurseAlterRecordReq baseRecord = captureAddRecords()[0];
        AccountPurseAlterRecordReq giftRecord = captureAddWithTermRecords()[0];
        assertNotNull(baseRecord.getJoinRecordKey());
        assertFalse(baseRecord.getJoinRecordKey().isBlank());
        assertEquals(baseRecord.getJoinRecordKey(), giftRecord.getJoinRecordKey());
        assertNull(giftRecord.getExpire().getTime());
    }

    /**
     * 免费套餐: 入账成功即写购买成功记录, 购买单号与额度流水关联键一致
     */
    @Test
    @DisplayName("免费套餐: 写入购买成功记录")
    void freePackageShouldRecordSuccess() {
        SupplierPurchaseGoodsSeatReq req = supplierReq(PaymentEnum.PayType.MARKETING, 9L, null);
        when(virtualPackageApi.getPackage(9L)).thenReturn(seatPackage(9L, Money.ZERO, 3L, 2L,
                null, null, AccountEnum.Identity.SUPPLIER));

        goodsSeatService.supplierPurchaseGoodsSeat(req);

        PackagePurchaseRecordReq record = captureRecordSuccess();
        assertEquals(9L, record.getPackageId());
        assertEquals(PackageEnum.Type.SEAT, record.getPackageType());
        assertEquals(ACCOUNT_ID, record.getAccountId());
        assertEquals(PurseEnum.User.SUPPLIER, record.getAccountType());
        assertEquals(Money.ZERO, record.getPurchasePrice());
        assertNotNull(record.getPurchaseNo());
        assertEquals(record.getPurchaseNo(), captureAddRecords()[0].getJoinRecordKey());
        verify(packagePurchaseRecordDomain, never()).reserve(any());
    }

    /**
     * 余额购买: 扣款与入账成功后写购买成功记录
     */
    @Test
    @DisplayName("套餐余额购买: 写入购买成功记录")
    void balancePackageShouldRecordSuccess() {
        SupplierPurchaseGoodsSeatReq req = supplierReq(PaymentEnum.PayType.MARKETING, 9L, null);
        when(virtualPackageApi.getPackage(9L)).thenReturn(seatPackage(9L, Money.of(100L), 2L, 0L,
                null, null, AccountEnum.Identity.SUPPLIER));
        when(paymentDomain.saveOrderPayRecord(any(), isNull())).thenReturn("T7");
        when(paymentDomain.alterPayState("T7", null)).thenReturn(true);

        goodsSeatService.supplierPurchaseGoodsSeat(req);

        PackagePurchaseRecordReq record = captureRecordSuccess();
        assertEquals(9L, record.getPackageId());
        assertEquals(Money.of(100L), record.getPurchasePrice());
        assertNotNull(record.getPurchaseNo());
        verify(packagePurchaseRecordDomain, never()).reserve(any());
    }

    /**
     * 三方支付下单: 写入待支付记录, 购买单号与支付单号一致
     */
    @Test
    @DisplayName("套餐三方支付: 下单预占待支付记录")
    void thirdPartyPackageShouldReservePending() {
        SupplierPurchaseGoodsSeatReq req = supplierReq(PaymentEnum.PayType.WX, 9L, null);
        when(virtualPackageApi.getPackage(9L)).thenReturn(seatPackage(9L, Money.of(100L), 4L, 1L,
                null, null, AccountEnum.Identity.SUPPLIER));

        OrderPayReq result = goodsSeatService.supplierPurchaseGoodsSeat(req);

        ArgumentCaptor<PackagePurchaseRecordReq> captor = ArgumentCaptor.forClass(PackagePurchaseRecordReq.class);
        verify(packagePurchaseRecordDomain).reserve(captor.capture());
        PackagePurchaseRecordReq record = captor.getValue();
        assertEquals(9L, record.getPackageId());
        assertEquals(PackageEnum.Type.SEAT, record.getPackageType());
        assertNotNull(record.getPurchaseNo());
        assertEquals(result.getOrderNo(), record.getPurchaseNo());
        GoodsSeatOrderInfo orderInfo = JSONUtil.toBean(result.getOrderInfo(), GoodsSeatOrderInfo.class);
        assertEquals(record.getPurchaseNo(), orderInfo.getPurchaseNo());
        verify(packagePurchaseRecordDomain, never()).recordSuccess(any());
    }

    /**
     * 自定义数量商品位购买不属于套餐购买
     */
    @Test
    @DisplayName("自定义数量购买: 不写购买记录")
    void customPurchaseShouldNotRecord() {
        SupplierPurchaseGoodsSeatReq req = supplierReq(PaymentEnum.PayType.MARKETING, 0L, 2);
        when(accountPurseConfigDomain.querySupplierConfig()).thenReturn(supplierConfig(100, 1));
        when(paymentDomain.saveOrderPayRecord(any(), isNull())).thenReturn("T8");
        when(paymentDomain.alterPayState("T8", null)).thenReturn(true);

        goodsSeatService.supplierPurchaseGoodsSeat(req);

        verify(packagePurchaseRecordDomain, never()).recordSuccess(any());
        verify(packagePurchaseRecordDomain, never()).reserve(any());
    }

    /**
     * 赠送额度为 0: 只落基础额度一条流水
     */
    @Test
    @DisplayName("赠送额度为0: 只落一条 PACKAGE_BUY")
    void baseOnlyPackageShouldWriteSingleBuyFlow() {
        SupplierPurchaseGoodsSeatReq req = supplierReq(PaymentEnum.PayType.MARKETING, 9L, null);
        when(virtualPackageApi.getPackage(9L)).thenReturn(seatPackage(9L, Money.of(100L), 5L, 0L,
                null, null, AccountEnum.Identity.SUPPLIER));
        when(paymentDomain.saveOrderPayRecord(any(), isNull())).thenReturn("T4");
        when(paymentDomain.alterPayState("T4", null)).thenReturn(true);

        goodsSeatService.supplierPurchaseGoodsSeat(req);

        AccountPurseAlterRecordReq[] baseRecords = captureAddRecords();
        assertEquals(1, baseRecords.length);
        assertEquals(PurseEnum.AlterType.PACKAGE_BUY, baseRecords[0].getAlterType());
        assertEquals(Money.of(5), baseRecords[0].getAmount());
        verify(accountPurseDomain, never()).addAmountWithTerm(any());
    }

    /**
     * 基础额度为 0: 只落赠送额度一条流水
     */
    @Test
    @DisplayName("基础额度为0: 只落一条 PACKAGE_GIFT")
    void giftOnlyPackageShouldWriteSingleGiftFlow() {
        SupplierPurchaseGoodsSeatReq req = supplierReq(PaymentEnum.PayType.MARKETING, 9L, null);
        when(virtualPackageApi.getPackage(9L)).thenReturn(seatPackage(9L, Money.of(100L), 0L, 2L,
                null, null, AccountEnum.Identity.SUPPLIER));
        when(paymentDomain.saveOrderPayRecord(any(), isNull())).thenReturn("T5");
        when(paymentDomain.alterPayState("T5", null)).thenReturn(true);

        goodsSeatService.supplierPurchaseGoodsSeat(req);

        verify(accountPurseDomain, never()).addAmount(any());
        AccountPurseAlterRecordReq[] giftRecords = captureAddWithTermRecords();
        assertEquals(1, giftRecords.length);
        assertEquals(PurseEnum.AlterType.PACKAGE_GIFT, giftRecords[0].getAlterType());
        assertEquals(Money.of(2), giftRecords[0].getAmount());
        assertNotNull(giftRecords[0].getExpire());
        assertEquals(PurseEnum.TermType.GIFT, giftRecords[0].getExpire().getType());
        assertNull(giftRecords[0].getExpire().getTime());
    }

    /**
     * 基础额度有效期: 按套餐 baseValidityHours 设置限时充值
     */
    @Test
    @DisplayName("基础额度: 按套餐有效期走限时充值")
    void baseQuotaShouldUseTermRecharge() {
        SupplierPurchaseGoodsSeatReq req = supplierReq(PaymentEnum.PayType.MARKETING, 9L, null);
        VirtualPackageFacadeVO seatPackage = seatPackage(9L, Money.ZERO, 5L, 0L,
                null, null, AccountEnum.Identity.SUPPLIER);
        seatPackage.setBaseValidityHours(24);
        when(virtualPackageApi.getPackage(9L)).thenReturn(seatPackage);

        LocalDateTime before = LocalDateTime.now();
        goodsSeatService.supplierPurchaseGoodsSeat(req);
        LocalDateTime after = LocalDateTime.now();

        verify(accountPurseDomain, never()).addAmount(any());
        AccountPurseAlterRecordReq base = captureAddWithTermRecords()[0];
        assertEquals(PurseEnum.AlterType.PACKAGE_BUY, base.getAlterType());
        assertEquals(Money.of(5), base.getAmount());
        assertNotNull(base.getExpire());
        assertEquals(PurseEnum.TermType.BASE, base.getExpire().getType());
        assertFalse(base.getExpire().getTime().isBefore(before.plusHours(24)));
        assertFalse(base.getExpire().getTime().isAfter(after.plusHours(24)));
    }

    /**
     * 基础与赠送分别按各自有效期入账
     */
    @Test
    @DisplayName("基础与赠送: 分别按各自有效期入账")
    void baseAndGiftShouldUseTheirOwnValidity() {
        SupplierPurchaseGoodsSeatReq req = supplierReq(PaymentEnum.PayType.MARKETING, 9L, null);
        VirtualPackageFacadeVO seatPackage = seatPackage(9L, Money.ZERO, 5L, 2L,
                null, null, AccountEnum.Identity.SUPPLIER);
        seatPackage.setBaseValidityHours(24);
        seatPackage.setGiftValidityHours(48);
        when(virtualPackageApi.getPackage(9L)).thenReturn(seatPackage);

        goodsSeatService.supplierPurchaseGoodsSeat(req);

        verify(accountPurseDomain, never()).addAmount(any());
        AccountPurseAlterRecordReq[] records = captureAddWithTermRecords(2);
        AccountPurseAlterRecordReq base = findByAlterType(records, PurseEnum.AlterType.PACKAGE_BUY);
        AccountPurseAlterRecordReq gift = findByAlterType(records, PurseEnum.AlterType.PACKAGE_GIFT);
        assertEquals(PurseEnum.TermType.BASE, base.getExpire().getType());
        assertEquals(Money.of(5), base.getExpire().getAmount());
        assertEquals(PurseEnum.TermType.GIFT, gift.getExpire().getType());
        assertEquals(Money.of(2), gift.getExpire().getAmount());
    }

    /**
     * 赠送额度有效期: 按套餐 validityHours 设置限时充值
     */
    @Test
    @DisplayName("赠送额度: 按套餐有效期走限时充值")
    void giftQuotaShouldUseTermRecharge() {
        SupplierPurchaseGoodsSeatReq req = supplierReq(PaymentEnum.PayType.MARKETING, 9L, null);
        VirtualPackageFacadeVO seatPackage = seatPackage(9L, Money.ZERO, 0L, 2L,
                null, null, AccountEnum.Identity.SUPPLIER);
        seatPackage.setGiftValidityHours(24);
        when(virtualPackageApi.getPackage(9L)).thenReturn(seatPackage);

        LocalDateTime before = LocalDateTime.now();
        goodsSeatService.supplierPurchaseGoodsSeat(req);
        LocalDateTime after = LocalDateTime.now();

        verify(accountPurseDomain, never()).addAmount(any());
        AccountPurseAlterRecordReq[] giftRecords = captureAddWithTermRecords();
        assertEquals(1, giftRecords.length);
        assertNotNull(giftRecords[0].getExpire());
        assertEquals(PurseEnum.TermType.GIFT, giftRecords[0].getExpire().getType());
        assertEquals(Money.of(2), giftRecords[0].getExpire().getAmount());
        assertFalse(giftRecords[0].getExpire().getTime().isBefore(before.plusHours(24)));
        assertFalse(giftRecords[0].getExpire().getTime().isAfter(after.plusHours(24)));
    }

    /**
     * 达到限购: 账号+套餐维度只统计当前套餐
     */
    @Test
    @DisplayName("限购: 账号+套餐达到上限拒绝")
    void packagePurchaseLimitReachedShouldReject() {
        SupplierPurchaseGoodsSeatReq req = supplierReq(PaymentEnum.PayType.MARKETING, 9L, null);
        when(virtualPackageApi.getPackage(9L)).thenReturn(seatPackage(9L, Money.of(100L), 1L, 0L,
                2, PackageEnum.LimitDimension.ACCOUNT_PACKAGE, AccountEnum.Identity.SUPPLIER));
        when(packagePurchaseRecordDomain.countPurchased(ACCOUNT_ID, PurseEnum.User.SUPPLIER, List.of(9L)))
                .thenReturn(2L);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> goodsSeatService.supplierPurchaseGoodsSeat(req));

        assertTrue(exception.equalsCode(PackageErrorCode.PACKAGE_PURCHASE_LIMIT_EXCEEDED));
        verify(paymentDomain, never()).saveOrderPayRecord(any(), any());
        verify(accountPurseDomain, never()).addAmount(any());
        verify(accountPurseDomain, never()).addAmountWithTerm(any());
    }

    /**
     * 按类型限购: 统计范围覆盖同类型全部套餐
     */
    @Test
    @DisplayName("限购: 账号+类型使用同类型全部套餐ID")
    void packageTypeLimitShouldUseAllPackageIds() {
        SupplierPurchaseGoodsSeatReq req = supplierReq(PaymentEnum.PayType.MARKETING, 9L, null);
        when(virtualPackageApi.getPackage(9L)).thenReturn(seatPackage(9L, Money.ZERO, 1L, 0L,
                3, PackageEnum.LimitDimension.ACCOUNT_TYPE, AccountEnum.Identity.SUPPLIER));
        when(virtualPackageApi.listPackageIds(PackageEnum.Type.SEAT)).thenReturn(List.of(9L, 10L));
        when(packagePurchaseRecordDomain.countPurchased(ACCOUNT_ID, PurseEnum.User.SUPPLIER, List.of(9L, 10L)))
                .thenReturn(1L);

        goodsSeatService.supplierPurchaseGoodsSeat(req);

        verify(virtualPackageApi).listPackageIds(PackageEnum.Type.SEAT);
        verify(packagePurchaseRecordDomain).countPurchased(ACCOUNT_ID, PurseEnum.User.SUPPLIER, List.of(9L, 10L));
        assertEquals(1, captureAddRecords().length);
    }

    /**
     * 未配置限购: 不查流水
     */
    @Test
    @DisplayName("限购: 未配置不统计")
    void noPurchaseLimitShouldSkipCount() {
        SupplierPurchaseGoodsSeatReq req = supplierReq(PaymentEnum.PayType.MARKETING, 9L, null);
        when(virtualPackageApi.getPackage(9L)).thenReturn(seatPackage(9L, Money.ZERO, 1L, 0L,
                null, null, AccountEnum.Identity.SUPPLIER));

        goodsSeatService.supplierPurchaseGoodsSeat(req);

        verify(packagePurchaseRecordDomain, never()).countPurchased(any(), any(), any());
    }

    /**
     * 套餐不存在
     */
    @Test
    @DisplayName("套餐不存在: 抛 PACKAGE_NOT_FOUND")
    void missingPackageShouldReject() {
        SupplierPurchaseGoodsSeatReq req = supplierReq(PaymentEnum.PayType.MARKETING, 9L, null);
        when(virtualPackageApi.getPackage(9L)).thenReturn(null);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> goodsSeatService.supplierPurchaseGoodsSeat(req));

        assertTrue(exception.equalsCode(PackageErrorCode.PACKAGE_NOT_FOUND));
    }

    /**
     * 非席位套餐
     */
    @Test
    @DisplayName("非席位套餐: 参数错误拒绝")
    void nonSeatPackageShouldReject() {
        VirtualPackageFacadeVO computing = seatPackage(9L, Money.of(100L), 1L, 0L,
                null, null, AccountEnum.Identity.SUPPLIER);
        computing.setPackageType(PackageEnum.Type.COMPUTING);
        when(virtualPackageApi.getPackage(9L)).thenReturn(computing);
        SupplierPurchaseGoodsSeatReq req = supplierReq(PaymentEnum.PayType.MARKETING, 9L, null);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> goodsSeatService.supplierPurchaseGoodsSeat(req));

        assertTrue(exception.equalsCode(BaseErrorCode.PARAM));
        assertTrue(exception.getMessage().contains("不是商品席位套餐"));
    }

    /**
     * 停用或身份不在可售范围
     */
    @Test
    @DisplayName("套餐不可售: 停用或身份不在范围均拒绝")
    void packageNotSaleShouldReject() {
        VirtualPackageFacadeVO disabled = seatPackage(9L, Money.of(100L), 1L, 0L,
                null, null, AccountEnum.Identity.SUPPLIER);
        disabled.setState(CommonEnum.YesOrNo.NO);
        when(virtualPackageApi.getPackage(9L)).thenReturn(disabled);
        SupplierPurchaseGoodsSeatReq req = supplierReq(PaymentEnum.PayType.MARKETING, 9L, null);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> goodsSeatService.supplierPurchaseGoodsSeat(req));
        assertTrue(exception.equalsCode(PackageErrorCode.PACKAGE_NOT_SALE));

        VirtualPackageFacadeVO otherScope = seatPackage(9L, Money.of(100L), 1L, 0L,
                null, null, AccountEnum.Identity.CHANNEL);
        when(virtualPackageApi.getPackage(9L)).thenReturn(otherScope);
        BusinessException scopeException = assertThrows(BusinessException.class,
                () -> goodsSeatService.supplierPurchaseGoodsSeat(req));
        assertTrue(scopeException.equalsCode(PackageErrorCode.PACKAGE_NOT_SALE));
    }

    /**
     * 套餐余额不足: 不落额度流水、不置支付成功
     */
    @Test
    @DisplayName("套餐营销金不足: 抛错且不加额度")
    void packageMarketingGoldInsufficient() {
        SupplierPurchaseGoodsSeatReq req = supplierReq(PaymentEnum.PayType.MARKETING, 9L, null);
        when(virtualPackageApi.getPackage(9L)).thenReturn(seatPackage(9L, Money.of(100L), 1L, 0L,
                null, null, AccountEnum.Identity.SUPPLIER));
        when(paymentDomain.saveOrderPayRecord(any(), isNull())).thenReturn("T6");
        doThrow(new BusinessException(BaseErrorCode.CUSTOM, "余额不足"))
                .when(accountPurseDomain).subAmount(any());

        BusinessException exception = assertThrows(BusinessException.class,
                () -> goodsSeatService.supplierPurchaseGoodsSeat(req));

        assertTrue(exception.getMessage().contains("营销金余额不足"));
        verify(accountPurseDomain, never()).addAmount(any());
        verify(accountPurseDomain, never()).addAmountWithTerm(any());
        verify(paymentDomain, never()).alterPayState(any(), any());
    }

    /**
     * 三方支付: 只返回支付单, 回调再入账
     */
    @Test
    @DisplayName("套餐三方支付: 只返回支付单并携带套餐快照")
    void packageThirdPartyPayShouldReturnOrder() {
        SupplierPurchaseGoodsSeatReq req = supplierReq(PaymentEnum.PayType.WX, 9L, null);
        VirtualPackageFacadeVO seatPackage = seatPackage(9L, Money.of(100L), 4L, 1L,
                null, null, AccountEnum.Identity.SUPPLIER);
        seatPackage.setBaseValidityHours(12);
        seatPackage.setGiftValidityHours(24);
        when(virtualPackageApi.getPackage(9L)).thenReturn(seatPackage);

        OrderPayReq result = goodsSeatService.supplierPurchaseGoodsSeat(req);

        assertNotNull(result);
        assertEquals(Money.of(100), result.getPayAmount());
        GoodsSeatOrderInfo orderInfo = JSONUtil.toBean(result.getOrderInfo(), GoodsSeatOrderInfo.class);
        assertEquals(9L, orderInfo.getPackageId());
        assertEquals(4L, orderInfo.getBaseQuota());
        assertEquals(1L, orderInfo.getGiftQuota());
        assertEquals(12, orderInfo.getBaseValidityHours());
        assertEquals(24, orderInfo.getGiftValidityHours());
        assertNull(orderInfo.getValidityHours());
        verify(accountPurseDomain, never()).subAmount(any());
        verify(accountPurseDomain, never()).addAmount(any());
        verify(accountPurseDomain, never()).addAmountWithTerm(any());
        verify(paymentDomain, never()).saveOrderPayRecord(any(), any());
    }

    /**
     * 回调入账: 按快照写双流水
     */
    @Test
    @DisplayName("回调入账: 按套餐快照写基础/赠送流水")
    void callbackShouldAddPackageQuota() {
        GoodsSeatOrderInfo orderInfo = new GoodsSeatOrderInfo();
        orderInfo.setPackageId(9L);
        orderInfo.setSeatPackageName("基础席位");
        orderInfo.setBaseQuota(5L);
        orderInfo.setGiftQuota(2L);
        orderInfo.setBaseValidityHours(12);
        orderInfo.setGiftValidityHours(24);

        goodsSeatService.addSeatPackageQuota(ACCOUNT_ID, AccountEnum.Identity.SUPPLIER, orderInfo, "T9");

        verify(accountPurseDomain, never()).addAmount(any());
        AccountPurseAlterRecordReq[] records = captureAddWithTermRecords(2);
        AccountPurseAlterRecordReq baseRecord = findByAlterType(records, PurseEnum.AlterType.PACKAGE_BUY);
        assertEquals(PurseEnum.User.SUPPLIER, baseRecord.getAccountType());
        assertEquals(9L, baseRecord.getJoinRecordId());
        assertEquals("T9", baseRecord.getJoinRecordKey());
        assertEquals(PurseEnum.TermType.BASE, baseRecord.getExpire().getType());
        assertEquals(Money.of(5), baseRecord.getExpire().getAmount());

        AccountPurseAlterRecordReq giftRecord = findByAlterType(records, PurseEnum.AlterType.PACKAGE_GIFT);
        assertEquals(9L, giftRecord.getJoinRecordId());
        assertEquals("T9", giftRecord.getJoinRecordKey());
        assertEquals(PurseEnum.TermType.GIFT, giftRecord.getExpire().getType());
        assertEquals(Money.of(2), giftRecord.getExpire().getAmount());
    }

    /**
     * 历史支付快照只有 validityHours: 作为赠送有效期兜底, 基础永久
     */
    @Test
    @DisplayName("回调入账: 历史快照 validityHours 作为赠送有效期")
    void callbackShouldFallbackToLegacyValidity() {
        GoodsSeatOrderInfo orderInfo = new GoodsSeatOrderInfo();
        orderInfo.setPackageId(9L);
        orderInfo.setBaseQuota(5L);
        orderInfo.setGiftQuota(2L);
        orderInfo.setValidityHours(12);

        goodsSeatService.addSeatPackageQuota(ACCOUNT_ID, AccountEnum.Identity.SUPPLIER, orderInfo, "T9");

        AccountPurseAlterRecordReq baseRecord = captureAddRecords()[0];
        assertEquals(PurseEnum.AlterType.PACKAGE_BUY, baseRecord.getAlterType());
        AccountPurseAlterRecordReq giftRecord = captureAddWithTermRecords()[0];
        assertNotNull(giftRecord.getExpire());
        assertEquals(PurseEnum.TermType.GIFT, giftRecord.getExpire().getType());
        assertNotNull(giftRecord.getExpire().getTime());
    }

    /**
     * 三方支付: 不扣余额、不加位 (回调加位), 返回待拉起支付单
     */
    @Test
    @DisplayName("供应商购买席位: 微信支付只返回支付单")
    void supplierPurchaseByThirdPartyPay() {
        SupplierPurchaseGoodsSeatReq req = supplierReq(PaymentEnum.PayType.WX, 0L, 2);
        when(accountPurseConfigDomain.querySupplierConfig()).thenReturn(supplierConfig(100, 1));

        OrderPayReq result = goodsSeatService.supplierPurchaseGoodsSeat(req);

        assertEquals(Money.of(200), result.getOrderAmount());
        assertEquals(Money.of(200), result.getPayAmount());
        verify(accountPurseDomain, never()).subAmount(any());
        verify(accountPurseDomain, never()).addAmount(any());
        verify(accountPurseDomain, never()).addAmountWithTerm(any());
        verify(paymentDomain, never()).saveOrderPayRecord(any(), any());
    }

    /**
     * 营销金不足: 抛业务可读提示, 不加位、不改支付单状态
     */
    @Test
    @DisplayName("供应商购买席位: 营销金不足抛错且不加位")
    void supplierPurchaseMarketingGoldInsufficient() {
        SupplierPurchaseGoodsSeatReq req = supplierReq(PaymentEnum.PayType.MARKETING, 0L, 1);
        when(accountPurseConfigDomain.querySupplierConfig()).thenReturn(supplierConfig(100, 1));
        when(paymentDomain.saveOrderPayRecord(any(), isNull())).thenReturn("T3");
        doThrow(new BusinessException(BaseErrorCode.CUSTOM, "余额不足"))
                .when(accountPurseDomain).subAmount(any());

        BusinessException ex = assertThrows(BusinessException.class,
                () -> goodsSeatService.supplierPurchaseGoodsSeat(req));

        // BusinessException 的 message 由 ErrorCode 包装 (含 code 文案), 断言业务文案片段
        assertTrue(ex.getMessage().contains("营销金余额不足"));
        assertTrue(ex.equalsCode(BaseErrorCode.PARAM));
        verify(accountPurseDomain, never()).addAmount(any());
        verify(paymentDomain, never()).alterPayState(any(), any());
    }

    /**
     * 供应商ID为空: 直接拦截
     */
    @Test
    @DisplayName("供应商购买席位: supplierId 为空抛 PARAM")
    void supplierPurchaseWithoutSupplierId() {
        SupplierPurchaseGoodsSeatReq req = supplierReq(PaymentEnum.PayType.MARKETING, 0L, 1);
        req.setSupplierId(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> goodsSeatService.supplierPurchaseGoodsSeat(req));

        assertTrue(ex.equalsCode(BaseErrorCode.PARAM));
        verify(accountPurseDomain, never()).subAmount(any());
    }

    /**
     * 渠道商采购金: 金额修正后订单金额=实付, 返回 null
     */
    @Test
    @DisplayName("渠道商购买席位: 采购金单次扣款+加位, 订单金额=实付")
    void channelPurchaseByPurchaseGold() {
        ChannelPurchaseGoodsSeatReq req = new ChannelPurchaseGoodsSeatReq();
        req.setChannelId(ACCOUNT_ID);
        req.setPayType(PaymentEnum.PayType.PURCHASE);
        req.setSeatPackageId(0L);
        req.setPurchaseNum(2);
        ChannelConfigVO channelConfig = new ChannelConfigVO();
        channelConfig.setSeatOriginalPrice(Money.of(100));
        channelConfig.setPurchaseMinimumNum(1);
        when(accountPurseConfigDomain.defaultChannelConfig()).thenReturn(channelConfig);
        when(paymentDomain.saveOrderPayRecord(any(), isNull())).thenReturn("T4");
        when(paymentDomain.alterPayState("T4", null)).thenReturn(true);

        OrderPayReq result = goodsSeatService.channelPurchaseGoodsSeat(req);

        assertNull(result);
        OrderPayReq payReq = capturePayReq();
        assertEquals(Money.of(200), payReq.getOrderAmount());
        assertEquals(Money.of(200), payReq.getPayAmount());
        assertEquals(PurseEnum.Type.PURCHASE, captureSub().getPurseType());
        assertEquals(Money.of(2), captureAdd().getAmount());
        // 采购金即时支付: 支付单直接置成功并回填支付时间, 购买记录不应残留「待支付」
        verify(paymentDomain).alterPayState("T4", null);
    }

    /**
     * 平台赠送: 正常数量落一条 GOODS_SEAT 进账
     */
    @Test
    @DisplayName("平台赠送: 正数加位并记流水")
    void platformGiftSuccess() {
        SupplierPurchaseGoodsSeatReq req = new SupplierPurchaseGoodsSeatReq();
        req.setSupplierId(ACCOUNT_ID);
        req.setPurchaseNum(2);

        goodsSeatService.platformGiftGoodsSeat(req);

        AccountPurseAlterRecordReq add = captureAdd();
        assertEquals(PurseEnum.User.SUPPLIER, add.getAccountType());
        assertEquals(PurseEnum.Type.GOODS_SEAT, add.getPurseType());
        assertEquals(Money.of(2), add.getAmount());
        assertEquals(PurseEnum.AlterType.PLATFORM_GIFT_GOODS_SEAT, add.getAlterType());
    }

    /**
     * 平台赠送: 数量为空/0/负数一律拦截 (负数会反向扣减席位)
     */
    @Test
    @DisplayName("平台赠送: 数量非正抛 PARAM")
    void platformGiftRejectsNonPositiveNum() {
        for (Integer purchaseNum : new Integer[]{null, 0, -1}) {
            SupplierPurchaseGoodsSeatReq req = new SupplierPurchaseGoodsSeatReq();
            req.setSupplierId(ACCOUNT_ID);
            req.setPurchaseNum(purchaseNum);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> goodsSeatService.platformGiftGoodsSeat(req));
            assertTrue(ex.equalsCode(BaseErrorCode.PARAM));
        }
        verify(accountPurseDomain, never()).addAmount(any());
    }

    /**
     * 平台赠送: 供应商ID为空拦截
     */
    @Test
    @DisplayName("平台赠送: supplierId 为空抛 PARAM")
    void platformGiftRejectsNullSupplier() {
        SupplierPurchaseGoodsSeatReq req = new SupplierPurchaseGoodsSeatReq();
        req.setPurchaseNum(1);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> goodsSeatService.platformGiftGoodsSeat(req));

        assertTrue(ex.equalsCode(BaseErrorCode.PARAM));
        verify(accountPurseDomain, never()).addAmount(any());
    }

    /**
     * 提交审核扣位: 1 个 = 1 分
     */
    @Test
    @DisplayName("提交审核扣位: 1 个商品位=1 分, alterType=15")
    void supplierSubmitSubGoodsSeatShouldUseOneCentPerSeat() {
        goodsSeatService.supplierSubmitSubGoodsSeat(ACCOUNT_ID, "SPU001");

        AccountPurseAlterRecordReq sub = captureSub();
        assertEquals(PurseEnum.User.SUPPLIER, sub.getAccountType());
        assertEquals(PurseEnum.Type.GOODS_SEAT, sub.getPurseType());
        assertEquals(PurseEnum.AlterType.SUPPLIER_GOODS_POSITION_SUB, sub.getAlterType());
        assertEquals(Money.of(1), sub.getAmount());
        assertEquals("SPU001", sub.getJoinRecordKey());
    }

    /**
     * 拒绝/终止退位: 1 个 = 1 分
     */
    @Test
    @DisplayName("拒绝/终止退位: 1 个商品位=1 分, alterType=14")
    void goodsAuditFailAddGoodsSeatShouldUseOneCentPerSeat() {
        goodsSeatService.goodsAuditFailAddGoodsSeat(ACCOUNT_ID, "SPU001");

        AccountPurseAlterRecordReq refund = captureRefundAdd();
        assertEquals(PurseEnum.User.SUPPLIER, refund.getAccountType());
        assertEquals(PurseEnum.Type.GOODS_SEAT, refund.getPurseType());
        assertEquals(PurseEnum.AlterType.SUPPLIER_GOODS_POSITION_ADD, refund.getAlterType());
        assertEquals(Money.of(1), refund.getAmount());
        assertEquals("SPU001", refund.getJoinRecordKey());
    }

    /**
     * 渠道商扣位: N 个 = N 分
     */
    @Test
    @DisplayName("渠道商扣位: 3 个商品位=3 分, alterType=19")
    void channelSubGoodsSeatShouldUseOneCentPerSeat() {
        goodsSeatService.channelSubGoodsSeat(PurseEnum.User.CHANNEL, ACCOUNT_ID, 3, "SPU002");

        AccountPurseAlterRecordReq sub = captureSub();
        assertEquals(PurseEnum.User.CHANNEL, sub.getAccountType());
        assertEquals(PurseEnum.Type.GOODS_SEAT, sub.getPurseType());
        assertEquals(PurseEnum.AlterType.GOODS_POSITION_SUB, sub.getAlterType());
        assertEquals(Money.of(3), sub.getAmount());
        assertEquals("SPU002", sub.getJoinRecordKey());
    }

    /**
     * 渠道商返位: N 个 = N 分, 记 GOODS_POSITION_ADD
     */
    @Test
    @DisplayName("渠道商返位: 3 个商品位=3 分, alterType=20(GOODS_POSITION_ADD)")
    void channelAddGoodsSeatShouldUseOneCentPerSeat() {
        goodsSeatService.channelAddGoodsSeat(PurseEnum.User.CHANNEL, ACCOUNT_ID, 3, "SPU002");

        AccountPurseAlterRecordReq refund = captureRefundAdd();
        assertEquals(PurseEnum.User.CHANNEL, refund.getAccountType());
        assertEquals(PurseEnum.Type.GOODS_SEAT, refund.getPurseType());
        assertEquals(PurseEnum.AlterType.GOODS_POSITION_ADD, refund.getAlterType());
        assertEquals(Money.of(3), refund.getAmount());
        assertEquals("SPU002", refund.getJoinRecordKey());
    }

    /**
     * 渠道商返位: 数量为空/0/负数或渠道商为空一律忽略, 不落流水
     */
    @Test
    @DisplayName("渠道商返位: 数量非正或渠道商为空直接忽略")
    void channelAddGoodsSeatShouldIgnoreInvalidInput() {
        goodsSeatService.channelAddGoodsSeat(PurseEnum.User.CHANNEL, ACCOUNT_ID, null, "SPU002");
        goodsSeatService.channelAddGoodsSeat(PurseEnum.User.CHANNEL, ACCOUNT_ID, 0, "SPU002");
        goodsSeatService.channelAddGoodsSeat(PurseEnum.User.CHANNEL, ACCOUNT_ID, -1, "SPU002");
        goodsSeatService.channelAddGoodsSeat(PurseEnum.User.CHANNEL, null, 1, "SPU002");

        verify(accountPurseDomain, never()).refundAddAmount(any());
        verify(accountPurseDomain, never()).addAmount(any());
        verify(accountPurseDomain, never()).subAmount(any());
    }

    /**
     * 构造供应商购买入参
     *
     * @param payType       支付方式
     * @param seatPackageId 套餐ID (0 自定义)
     * @param purchaseNum   购买数量
     * @return 购买入参
     */
    private SupplierPurchaseGoodsSeatReq supplierReq(PaymentEnum.PayType payType, Long seatPackageId, Integer purchaseNum) {
        SupplierPurchaseGoodsSeatReq req = new SupplierPurchaseGoodsSeatReq();
        req.setSupplierId(ACCOUNT_ID);
        req.setPayType(payType);
        req.setSeatPackageId(seatPackageId);
        req.setPurchaseNum(purchaseNum);
        return req;
    }

    /**
     * 供应商全局配置 (单席费用 + 最小购买量)
     *
     * @param skuSpaceFee       单席费用 (分)
     * @param purchaseMinimumNum 最小购买量
     * @return 供应商配置
     */
    private ConfigSupplierVO supplierConfig(Integer skuSpaceFee, Integer purchaseMinimumNum) {
        ConfigSupplierVO config = new ConfigSupplierVO();
        config.setSkuSpaceFee(skuSpaceFee);
        config.setPurchaseMinimumNum(purchaseMinimumNum);
        return config;
    }

    /**
     * 构造席位套餐快照
     *
     * @param id              套餐ID
     * @param price           套餐现价
     * @param baseQuota       基础额度
     * @param giftQuota       赠送额度
     * @param purchaseLimit   限购数量
     * @param limitDimension  限购维度
     * @param saleScope       可售身份
     * @return 套餐快照
     */
    private VirtualPackageFacadeVO seatPackage(Long id, Money price, Long baseQuota, Long giftQuota,
                                               Integer purchaseLimit, PackageEnum.LimitDimension limitDimension,
                                               AccountEnum.Identity... saleScope) {
        VirtualPackageFacadeVO seatPackage = new VirtualPackageFacadeVO();
        seatPackage.setId(id);
        seatPackage.setPackageName("基础席位");
        seatPackage.setPackageType(PackageEnum.Type.SEAT);
        seatPackage.setPackagePrice(price);
        seatPackage.setBaseQuota(baseQuota);
        seatPackage.setGiftQuota(giftQuota);
        seatPackage.setPurchaseLimit(purchaseLimit);
        seatPackage.setLimitDimension(limitDimension);
        seatPackage.setState(CommonEnum.YesOrNo.YES);
        seatPackage.setSaleScope(List.of(saleScope));
        return seatPackage;
    }

    /**
     * 捕获套餐基础额度入账流水
     *
     * @return 流水数组
     */
    private AccountPurseAlterRecordReq[] captureAddRecords() {
        ArgumentCaptor<AccountPurseAlterRecordReq[]> captor =
                ArgumentCaptor.forClass(AccountPurseAlterRecordReq[].class);
        verify(accountPurseDomain).addAmount(captor.capture());
        return captor.getValue();
    }

    private AccountPurseAlterRecordReq[] captureAddWithTermRecords() {
        ArgumentCaptor<AccountPurseAlterRecordReq[]> captor =
                ArgumentCaptor.forClass(AccountPurseAlterRecordReq[].class);
        verify(accountPurseDomain).addAmountWithTerm(captor.capture());
        return captor.getValue();
    }

    /**
     * 捕获多次限时充值调用并展平为单条数组
     *
     * @param expectedCalls 期望调用次数
     * @return 展平后的流水数组
     */
    private AccountPurseAlterRecordReq[] captureAddWithTermRecords(int expectedCalls) {
        ArgumentCaptor<AccountPurseAlterRecordReq[]> captor =
                ArgumentCaptor.forClass(AccountPurseAlterRecordReq[].class);
        verify(accountPurseDomain, times(expectedCalls)).addAmountWithTerm(captor.capture());
        return captor.getAllValues().stream()
                .flatMap(Arrays::stream)
                .toArray(AccountPurseAlterRecordReq[]::new);
    }

    /**
     * 按交易类型查找流水
     *
     * @param records   流水数组
     * @param alterType 交易类型
     * @return 命中的流水
     */
    private AccountPurseAlterRecordReq findByAlterType(AccountPurseAlterRecordReq[] records,
                                                       PurseEnum.AlterType alterType) {
        return Arrays.stream(records)
                .filter(record -> record.getAlterType() == alterType)
                .findFirst()
                .orElseThrow();
    }

    /**
     * 捕获购买成功记录
     *
     * @return 购买记录请求
     */
    private PackagePurchaseRecordReq captureRecordSuccess() {
        ArgumentCaptor<PackagePurchaseRecordReq> captor = ArgumentCaptor.forClass(PackagePurchaseRecordReq.class);
        verify(packagePurchaseRecordDomain).recordSuccess(captor.capture());
        return captor.getValue();
    }

    /**
     * 捕获落库的支付单入参
     *
     * @return 支付入参
     */
    private OrderPayReq capturePayReq() {
        ArgumentCaptor<OrderPayReq> captor = ArgumentCaptor.forClass(OrderPayReq.class);
        verify(paymentDomain).saveOrderPayRecord(captor.capture(), isNull());
        return captor.getValue();
    }

    /**
     * 捕获最后一次扣款动账
     *
     * @return 动账入参
     */
    private AccountPurseAlterRecordReq captureSub() {
        ArgumentCaptor<AccountPurseAlterRecordReq> captor = ArgumentCaptor.forClass(AccountPurseAlterRecordReq.class);
        verify(accountPurseDomain).subAmount(captor.capture());
        return captor.getValue();
    }

    /**
     * 捕获最后一次加额动账
     *
     * @return 动账入参
     */
    private AccountPurseAlterRecordReq captureAdd() {
        ArgumentCaptor<AccountPurseAlterRecordReq> captor = ArgumentCaptor.forClass(AccountPurseAlterRecordReq.class);
        verify(accountPurseDomain).addAmount(captor.capture());
        return captor.getValue();
    }

    /**
     * 捕获退位返还动账 (refundAddAmount)
     *
     * @return 动账入参
     */
    private AccountPurseAlterRecordReq captureRefundAdd() {
        ArgumentCaptor<AccountPurseAlterRecordReq> captor = ArgumentCaptor.forClass(AccountPurseAlterRecordReq.class);
        verify(accountPurseDomain).refundAddAmount(captor.capture());
        return captor.getValue();
    }
}
