package com.newzkl.platform.base.biz.finance.application.purse.service.impl;

import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.VirtualPackageApi;
import com.newzkl.platform.base.biz.finance.domain.pay.service.PaymentDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.PackagePurchaseRecordDomain;
import com.newzkl.platform.base.biz.finance.model.pay.res.ComputingPackageOrderInfo;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.PackagePurchaseRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.SupplierPurchaseComputingPackageReq;
import com.newzkl.platform.base.biz.market.facade.model.VirtualPackageFacadeVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.OrderPayReq;
import com.newzkl.platform.base.common.ddd.model.constant.PackageErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.PackageEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 算力套餐购买服务测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("算力套餐购买")
class ComputingPackagePurchaseServiceTest {

    private static final Long SUPPLIER_ID = 1L;

    @Mock
    private AccountPurseDomain accountPurseDomain;
    @Mock
    private PaymentDomain paymentDomain;
    @Mock
    private VirtualPackageApi virtualPackageApi;

    @Mock
    private PackagePurchaseRecordDomain packagePurchaseRecordDomain;

    private ComputingRechargeServiceImpl computingRechargeService;

    @BeforeEach
    void setUp() {
        computingRechargeService = new ComputingRechargeServiceImpl(accountPurseDomain, paymentDomain,
                virtualPackageApi, packagePurchaseRecordDomain);
    }

    @Test
    @DisplayName("营销金购买: 扣营销金 + 基础/赠送算力入账, 赠送带有效期")
    void shouldPurchaseByMarketingGold() {
        when(virtualPackageApi.getPackage(9L)).thenReturn(computingPackage(Money.of(100L), 1000L, 200L,
                null, 24, null));
        when(paymentDomain.saveOrderPayRecord(any(), isNull())).thenReturn("T1");
        when(paymentDomain.alterPayState("T1", null)).thenReturn(true);

        OrderPayReq result = computingRechargeService.purchaseComputingPackage(purchaseReq(PaymentEnum.PayType.MARKETING));

        assertNull(result);
        OrderPayReq payReq = capturePayReq();
        assertEquals(EarningsEnum.ConsumeType.COMPUTING_PACKAGE, payReq.getConsumeType());
        ComputingPackageOrderInfo orderInfo = JSONUtil.toBean(payReq.getOrderInfo(),
                ComputingPackageOrderInfo.class);
        assertEquals(9L, orderInfo.getPackageId());
        assertEquals(1000L, orderInfo.getBaseQuota());
        assertEquals(200L, orderInfo.getGiftQuota());
        assertNull(orderInfo.getBaseValidityHours());
        assertEquals(24, orderInfo.getGiftValidityHours());
        assertNull(orderInfo.getValidityHours());

        AccountPurseAlterRecordReq marketingSub = captureSub();
        assertEquals(PurseEnum.Type.MARKETING, marketingSub.getPurseType());
        assertEquals(PurseEnum.AlterType.COMPUTING_RECHARGE, marketingSub.getAlterType());
        assertEquals(Money.of(100L), marketingSub.getAmount());
        assertEquals(9L, marketingSub.getJoinRecordId());
        assertEquals("T1", marketingSub.getJoinRecordKey());

        AccountPurseAlterRecordReq base = captureAdd()[0];
        assertEquals(PurseEnum.Type.COMPUTING, base.getPurseType());
        assertEquals(PurseEnum.AlterType.PACKAGE_BUY, base.getAlterType());
        assertEquals(Money.of(1000L), base.getAmount());
        assertEquals(9L, base.getJoinRecordId());
        assertEquals("T1", base.getJoinRecordKey());

        AccountPurseAlterRecordReq gift = captureAddWithTerm()[0];
        assertEquals(PurseEnum.AlterType.PACKAGE_GIFT, gift.getAlterType());
        assertEquals(Money.of(200L), gift.getAmount());
        assertEquals(9L, gift.getJoinRecordId());
        assertNotNull(gift.getExpire());
        assertEquals(PurseEnum.TermType.GIFT, gift.getExpire().getType());
    }

    @Test
    @DisplayName("赠送额度无有效期: 仍落 GIFT 明细, 不计入限时额度")
    void giftWithoutValidityShouldStillTrackGift() {
        when(virtualPackageApi.getPackage(9L)).thenReturn(computingPackage(Money.of(100L), 1000L, 200L,
                null, null, null));
        when(paymentDomain.saveOrderPayRecord(any(), isNull())).thenReturn("T1");
        when(paymentDomain.alterPayState("T1", null)).thenReturn(true);

        computingRechargeService.purchaseComputingPackage(purchaseReq(PaymentEnum.PayType.MARKETING));

        AccountPurseAlterRecordReq base = captureAdd()[0];
        assertEquals(PurseEnum.AlterType.PACKAGE_BUY, base.getAlterType());
        AccountPurseAlterRecordReq gift = captureAddWithTerm()[0];
        assertEquals(PurseEnum.AlterType.PACKAGE_GIFT, gift.getAlterType());
        assertNotNull(gift.getExpire());
        assertEquals(PurseEnum.TermType.GIFT, gift.getExpire().getType());
        assertNull(gift.getExpire().getTime());
    }

    @Test
    @DisplayName("基础额度有效期: 走限时充值并写入 BASE 明细")
    void baseValidityShouldUseTermRecharge() {
        when(virtualPackageApi.getPackage(9L)).thenReturn(computingPackage(Money.of(100L), 1000L, 0L,
                24, null, null));
        when(paymentDomain.saveOrderPayRecord(any(), isNull())).thenReturn("T1");
        when(paymentDomain.alterPayState("T1", null)).thenReturn(true);

        computingRechargeService.purchaseComputingPackage(purchaseReq(PaymentEnum.PayType.MARKETING));

        verify(accountPurseDomain, never()).addAmount(any());
        AccountPurseAlterRecordReq base = captureAddWithTerm()[0];
        assertEquals(PurseEnum.AlterType.PACKAGE_BUY, base.getAlterType());
        assertEquals(Money.of(1000L), base.getAmount());
        assertNotNull(base.getExpire());
        assertEquals(PurseEnum.TermType.BASE, base.getExpire().getType());
    }

    @Test
    @DisplayName("基础与赠送: 分别按各自有效期入账")
    void baseAndGiftShouldUseTheirOwnValidity() {
        when(virtualPackageApi.getPackage(9L)).thenReturn(computingPackage(Money.of(100L), 1000L, 200L,
                24, 48, null));
        when(paymentDomain.saveOrderPayRecord(any(), isNull())).thenReturn("T1");
        when(paymentDomain.alterPayState("T1", null)).thenReturn(true);

        computingRechargeService.purchaseComputingPackage(purchaseReq(PaymentEnum.PayType.MARKETING));

        verify(accountPurseDomain, never()).addAmount(any());
        AccountPurseAlterRecordReq[] records = captureAddWithTerm(2);
        AccountPurseAlterRecordReq base = findByAlterType(records, PurseEnum.AlterType.PACKAGE_BUY);
        AccountPurseAlterRecordReq gift = findByAlterType(records, PurseEnum.AlterType.PACKAGE_GIFT);
        assertEquals(PurseEnum.TermType.BASE, base.getExpire().getType());
        assertEquals(Money.of(1000L), base.getExpire().getAmount());
        assertEquals(PurseEnum.TermType.GIFT, gift.getExpire().getType());
        assertEquals(Money.of(200L), gift.getExpire().getAmount());
    }

    @Test
    @DisplayName("免费套餐: 不落支付单, 直接入账")
    void freePackageShouldAddDirectly() {
        when(virtualPackageApi.getPackage(9L)).thenReturn(computingPackage(Money.ZERO, 5L, 0L,
                null, null, null));

        OrderPayReq result = computingRechargeService.purchaseComputingPackage(purchaseReq(PaymentEnum.PayType.MARKETING));

        assertNull(result);
        verify(paymentDomain, never()).saveOrderPayRecord(any(), any());
        AccountPurseAlterRecordReq base = captureAdd()[0];
        assertEquals(PurseEnum.AlterType.PACKAGE_BUY, base.getAlterType());
        assertEquals(Money.of(5L), base.getAmount());
        assertNotNull(base.getJoinRecordKey());
        verify(accountPurseDomain, never()).addAmountWithTerm(any());
    }

    @Test
    @DisplayName("三方支付: 只返回支付单, 不动账")
    void thirdPartyPayShouldOnlyReturnOrder() {
        when(virtualPackageApi.getPackage(9L)).thenReturn(computingPackage(Money.of(100L), 1000L, 200L,
                null, null, null));

        OrderPayReq result = computingRechargeService.purchaseComputingPackage(purchaseReq(PaymentEnum.PayType.WX));

        assertNotNull(result);
        assertEquals(PaymentEnum.PayType.WX, result.getPayType());
        verify(paymentDomain, never()).saveOrderPayRecord(any(), any());
        verify(accountPurseDomain, never()).subAmount(any());
        verify(accountPurseDomain, never()).addAmount(any());
        verify(accountPurseDomain, never()).addAmountWithTerm(any());
    }

    @Test
    @DisplayName("免费套餐: 写入购买成功记录")
    void freePackageShouldRecordSuccess() {
        when(virtualPackageApi.getPackage(9L)).thenReturn(computingPackage(Money.ZERO, 5L, 0L,
                null, null, null));

        computingRechargeService.purchaseComputingPackage(purchaseReq(PaymentEnum.PayType.MARKETING));

        PackagePurchaseRecordReq record = captureRecordSuccess();
        assertEquals(9L, record.getPackageId());
        assertEquals(PackageEnum.Type.COMPUTING, record.getPackageType());
        assertEquals(SUPPLIER_ID, record.getAccountId());
        assertEquals(PurseEnum.User.SUPPLIER, record.getAccountType());
        assertEquals(Money.ZERO, record.getPurchasePrice());
        assertNotNull(record.getPurchaseNo());
        assertEquals(record.getPurchaseNo(), captureAdd()[0].getJoinRecordKey());
        verify(packagePurchaseRecordDomain, never()).reserve(any());
    }

    @Test
    @DisplayName("营销金购买: 写入购买成功记录")
    void marketingPackageShouldRecordSuccess() {
        when(virtualPackageApi.getPackage(9L)).thenReturn(computingPackage(Money.of(100L), 1000L, 0L,
                null, null, null));
        when(paymentDomain.saveOrderPayRecord(any(), isNull())).thenReturn("T1");
        when(paymentDomain.alterPayState("T1", null)).thenReturn(true);

        computingRechargeService.purchaseComputingPackage(purchaseReq(PaymentEnum.PayType.MARKETING));

        PackagePurchaseRecordReq record = captureRecordSuccess();
        assertEquals(Money.of(100L), record.getPurchasePrice());
        assertNotNull(record.getPurchaseNo());
        verify(packagePurchaseRecordDomain, never()).reserve(any());
    }

    @Test
    @DisplayName("三方支付: 下单预占待支付记录")
    void thirdPartyPayShouldReservePending() {
        when(virtualPackageApi.getPackage(9L)).thenReturn(computingPackage(Money.of(100L), 1000L, 0L,
                null, null, null));

        OrderPayReq result = computingRechargeService.purchaseComputingPackage(purchaseReq(PaymentEnum.PayType.WX));

        ArgumentCaptor<PackagePurchaseRecordReq> captor = ArgumentCaptor.forClass(PackagePurchaseRecordReq.class);
        verify(packagePurchaseRecordDomain).reserve(captor.capture());
        PackagePurchaseRecordReq record = captor.getValue();
        assertEquals(9L, record.getPackageId());
        assertEquals(PackageEnum.Type.COMPUTING, record.getPackageType());
        assertEquals(result.getOrderNo(), record.getPurchaseNo());
        ComputingPackageOrderInfo orderInfo = JSONUtil.toBean(result.getOrderInfo(),
                ComputingPackageOrderInfo.class);
        assertEquals(record.getPurchaseNo(), orderInfo.getPurchaseNo());
        verify(packagePurchaseRecordDomain, never()).recordSuccess(any());
    }

    @Test
    @DisplayName("达到限购: 拒绝下单")
    void limitReachedShouldReject() {
        when(virtualPackageApi.getPackage(9L)).thenReturn(computingPackage(Money.of(100L), 1000L, 0L,
                null, null, 1));
        when(packagePurchaseRecordDomain.countPurchased(SUPPLIER_ID, PurseEnum.User.SUPPLIER, List.of(9L)))
                .thenReturn(1L);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> computingRechargeService.purchaseComputingPackage(purchaseReq(PaymentEnum.PayType.MARKETING)));

        assertTrue(exception.equalsCode(PackageErrorCode.PACKAGE_PURCHASE_LIMIT_EXCEEDED));
        verify(paymentDomain, never()).saveOrderPayRecord(any(), any());
    }

    @Test
    @DisplayName("回调入账: 按快照写基础/赠送算力流水")
    void callbackShouldAddBySnapshot() {
        ComputingPackageOrderInfo orderInfo = new ComputingPackageOrderInfo();
        orderInfo.setPackageId(9L);
        orderInfo.setPackageName("算力包");
        orderInfo.setBaseQuota(5L);
        orderInfo.setGiftQuota(2L);
        orderInfo.setBaseValidityHours(12);
        orderInfo.setGiftValidityHours(24);

        computingRechargeService.addComputingPackageQuota(SUPPLIER_ID, AccountEnum.Identity.SUPPLIER, orderInfo,
                "T9", PaymentEnum.PayType.WX);

        verify(accountPurseDomain, never()).addAmount(any());
        AccountPurseAlterRecordReq[] records = captureAddWithTerm(2);
        AccountPurseAlterRecordReq base = findByAlterType(records, PurseEnum.AlterType.PACKAGE_BUY);
        assertEquals(9L, base.getJoinRecordId());
        assertEquals("T9", base.getJoinRecordKey());
        assertEquals(PurseEnum.TermType.BASE, base.getExpire().getType());
        AccountPurseAlterRecordReq gift = findByAlterType(records, PurseEnum.AlterType.PACKAGE_GIFT);
        assertEquals(9L, gift.getJoinRecordId());
        assertEquals("T9", gift.getJoinRecordKey());
        assertEquals(PurseEnum.TermType.GIFT, gift.getExpire().getType());
    }

    @Test
    @DisplayName("回调入账: 历史快照 validityHours 作为赠送有效期")
    void callbackShouldFallbackToLegacyValidity() {
        ComputingPackageOrderInfo orderInfo = new ComputingPackageOrderInfo();
        orderInfo.setPackageId(9L);
        orderInfo.setBaseQuota(5L);
        orderInfo.setGiftQuota(2L);
        orderInfo.setValidityHours(12);

        computingRechargeService.addComputingPackageQuota(SUPPLIER_ID, AccountEnum.Identity.SUPPLIER, orderInfo,
                "T9", PaymentEnum.PayType.WX);

        AccountPurseAlterRecordReq base = captureAdd()[0];
        assertEquals(PurseEnum.AlterType.PACKAGE_BUY, base.getAlterType());
        AccountPurseAlterRecordReq gift = captureAddWithTerm()[0];
        assertNotNull(gift.getExpire());
        assertEquals(PurseEnum.TermType.GIFT, gift.getExpire().getType());
        assertNotNull(gift.getExpire().getTime());
    }

    private SupplierPurchaseComputingPackageReq purchaseReq(PaymentEnum.PayType payType) {
        SupplierPurchaseComputingPackageReq req = new SupplierPurchaseComputingPackageReq();
        req.setSupplierId(SUPPLIER_ID);
        req.setComputingPackageId(9L);
        req.setPayType(payType);
        return req;
    }

    private VirtualPackageFacadeVO computingPackage(Money price, Long baseQuota, Long giftQuota,
                                                    Integer baseValidityHours, Integer giftValidityHours,
                                                    Integer purchaseLimit) {
        VirtualPackageFacadeVO computingPackage = new VirtualPackageFacadeVO();
        computingPackage.setId(9L);
        computingPackage.setPackageName("算力包");
        computingPackage.setPackageType(PackageEnum.Type.COMPUTING);
        computingPackage.setPackagePrice(price);
        computingPackage.setBaseQuota(baseQuota);
        computingPackage.setGiftQuota(giftQuota);
        computingPackage.setBaseValidityHours(baseValidityHours);
        computingPackage.setGiftValidityHours(giftValidityHours);
        computingPackage.setPurchaseLimit(purchaseLimit);
        computingPackage.setLimitDimension(PackageEnum.LimitDimension.ACCOUNT_PACKAGE);
        computingPackage.setState(CommonEnum.YesOrNo.YES);
        computingPackage.setSaleScope(List.of(AccountEnum.Identity.SUPPLIER));
        return computingPackage;
    }

    private PackagePurchaseRecordReq captureRecordSuccess() {
        ArgumentCaptor<PackagePurchaseRecordReq> captor = ArgumentCaptor.forClass(PackagePurchaseRecordReq.class);
        verify(packagePurchaseRecordDomain).recordSuccess(captor.capture());
        return captor.getValue();
    }

    private OrderPayReq capturePayReq() {
        ArgumentCaptor<OrderPayReq> captor = ArgumentCaptor.forClass(OrderPayReq.class);
        verify(paymentDomain).saveOrderPayRecord(captor.capture(), isNull());
        return captor.getValue();
    }

    private AccountPurseAlterRecordReq captureSub() {
        ArgumentCaptor<AccountPurseAlterRecordReq[]> captor =
                ArgumentCaptor.forClass(AccountPurseAlterRecordReq[].class);
        verify(accountPurseDomain).subAmount(captor.capture());
        return captor.getValue()[0];
    }

    private AccountPurseAlterRecordReq[] captureAdd() {
        ArgumentCaptor<AccountPurseAlterRecordReq[]> captor =
                ArgumentCaptor.forClass(AccountPurseAlterRecordReq[].class);
        verify(accountPurseDomain).addAmount(captor.capture());
        return captor.getValue();
    }

    private AccountPurseAlterRecordReq[] captureAddWithTerm() {
        ArgumentCaptor<AccountPurseAlterRecordReq[]> captor =
                ArgumentCaptor.forClass(AccountPurseAlterRecordReq[].class);
        verify(accountPurseDomain).addAmountWithTerm(captor.capture());
        return captor.getValue();
    }

    private AccountPurseAlterRecordReq[] captureAddWithTerm(int expectedCalls) {
        ArgumentCaptor<AccountPurseAlterRecordReq[]> captor =
                ArgumentCaptor.forClass(AccountPurseAlterRecordReq[].class);
        verify(accountPurseDomain, times(expectedCalls)).addAmountWithTerm(captor.capture());
        return captor.getAllValues().stream()
                .flatMap(Arrays::stream)
                .toArray(AccountPurseAlterRecordReq[]::new);
    }

    private AccountPurseAlterRecordReq findByAlterType(AccountPurseAlterRecordReq[] records,
                                                       PurseEnum.AlterType alterType) {
        return Arrays.stream(records)
                .filter(record -> record.getAlterType() == alterType)
                .findFirst()
                .orElseThrow();
    }
}
