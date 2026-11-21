package com.newzkl.platform.base.biz.finance.application.purse.service.impl;

import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.VirtualPackageApi;
import com.newzkl.platform.base.biz.finance.domain.pay.service.PaymentDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.PackagePurchaseRecordDomain;
import com.newzkl.platform.base.biz.finance.model.pay.res.BlockchainPackageOrderInfo;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.BlockchainPackagePurchaseReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.PackagePurchaseRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO;
import com.newzkl.platform.base.biz.market.facade.model.VirtualPackageFacadeVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.OrderPayReq;
import com.newzkl.platform.base.common.ddd.model.constant.PackageErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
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
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 上链次数套餐入账测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("上链次数套餐入账")
class BlockchainPackageServiceImplTest {

    private static final Long ACCOUNT_ID = 90001L;

    private static final String JOIN_RECORD_KEY = "T9";

    @Mock
    private AccountPurseDomain accountPurseDomain;

    @Mock
    private PaymentDomain paymentDomain;

    @Mock
    private VirtualPackageApi virtualPackageApi;

    @Mock
    private PackagePurchaseRecordDomain packagePurchaseRecordDomain;

    private BlockchainPackageServiceImpl blockchainPackageService;

    @BeforeEach
    void setUp() {
        blockchainPackageService = new BlockchainPackageServiceImpl(accountPurseDomain, paymentDomain,
                virtualPackageApi, packagePurchaseRecordDomain);
        lenient().when(accountPurseDomain.queryAccountPurse(any())).thenReturn(List.of(new AccountPurseVO()));
    }

    @Test
    @DisplayName("基础与赠送: 分别按各自有效期入账")
    void baseAndGiftShouldUseTheirOwnValidity() {
        BlockchainPackageOrderInfo orderInfo = orderInfo();
        orderInfo.setBaseValidityHours(24);
        orderInfo.setGiftValidityHours(48);

        blockchainPackageService.addBlockchainPackageQuota(ACCOUNT_ID, AccountEnum.Identity.SUPPLIER, orderInfo,
                JOIN_RECORD_KEY);

        verify(accountPurseDomain, never()).addAmount(any());
        AccountPurseAlterRecordReq[] records = captureAddWithTerm(2);
        AccountPurseAlterRecordReq base = findByAlterType(records, PurseEnum.AlterType.PACKAGE_BUY);
        assertEquals(PurseEnum.TermType.BASE, base.getExpire().getType());
        assertEquals(Money.of(5L), base.getExpire().getAmount());
        AccountPurseAlterRecordReq gift = findByAlterType(records, PurseEnum.AlterType.PACKAGE_GIFT);
        assertEquals(PurseEnum.TermType.GIFT, gift.getExpire().getType());
        assertEquals(Money.of(2L), gift.getExpire().getAmount());
    }

    @Test
    @DisplayName("永久赠送: 落 GIFT 明细但不计入限时额度")
    void permanentGiftShouldStillTrackGift() {
        BlockchainPackageOrderInfo orderInfo = orderInfo();

        blockchainPackageService.addBlockchainPackageQuota(ACCOUNT_ID, AccountEnum.Identity.SUPPLIER, orderInfo,
                JOIN_RECORD_KEY);

        AccountPurseAlterRecordReq base = captureAdd()[0];
        assertEquals(PurseEnum.AlterType.PACKAGE_BUY, base.getAlterType());
        AccountPurseAlterRecordReq gift = captureAddWithTerm()[0];
        assertNotNull(gift.getExpire());
        assertEquals(PurseEnum.TermType.GIFT, gift.getExpire().getType());
        assertNull(gift.getExpire().getTime());
    }

    @Test
    @DisplayName("历史快照: validityHours 作为赠送有效期")
    void legacyValidityShouldFallbackToGift() {
        BlockchainPackageOrderInfo orderInfo = orderInfo();
        orderInfo.setValidityHours(12);

        blockchainPackageService.addBlockchainPackageQuota(ACCOUNT_ID, AccountEnum.Identity.SUPPLIER, orderInfo,
                JOIN_RECORD_KEY);

        AccountPurseAlterRecordReq base = captureAdd()[0];
        assertEquals(PurseEnum.AlterType.PACKAGE_BUY, base.getAlterType());
        AccountPurseAlterRecordReq gift = captureAddWithTerm()[0];
        assertNotNull(gift.getExpire());
        assertEquals(PurseEnum.TermType.GIFT, gift.getExpire().getType());
        assertNotNull(gift.getExpire().getTime());
    }

    @Test
    @DisplayName("免费上链套餐: 写入购买成功记录")
    void freePackageShouldRecordSuccess() {
        when(virtualPackageApi.getPackage(9L)).thenReturn(chainPackage(Money.ZERO, 5L, 2L));

        blockchainPackageService.supplierPurchaseBlockchainPackage(purchaseReq(PaymentEnum.PayType.MARKETING));

        PackagePurchaseRecordReq record = captureRecordSuccess();
        assertEquals(9L, record.getPackageId());
        assertEquals(PackageEnum.Type.BLOCKCHAIN, record.getPackageType());
        assertEquals(ACCOUNT_ID, record.getAccountId());
        assertEquals(PurseEnum.User.SUPPLIER, record.getAccountType());
        assertEquals(Money.ZERO, record.getPurchasePrice());
        assertEquals(record.getPurchaseNo(), captureAdd()[0].getJoinRecordKey());
        verify(packagePurchaseRecordDomain, never()).reserve(any());
    }

    @Test
    @DisplayName("营销金购买上链套餐: 写入购买成功记录")
    void marketingPackageShouldRecordSuccess() {
        when(virtualPackageApi.getPackage(9L)).thenReturn(chainPackage(Money.of(100L), 5L, 0L));
        when(paymentDomain.saveOrderPayRecord(any(), isNull())).thenReturn("T1");
        when(paymentDomain.alterPayState("T1", null)).thenReturn(true);

        blockchainPackageService.supplierPurchaseBlockchainPackage(purchaseReq(PaymentEnum.PayType.MARKETING));

        PackagePurchaseRecordReq record = captureRecordSuccess();
        assertEquals(Money.of(100L), record.getPurchasePrice());
        assertNotNull(record.getPurchaseNo());
        verify(packagePurchaseRecordDomain, never()).reserve(any());
    }

    @Test
    @DisplayName("三方支付: 下单预占待支付记录")
    void thirdPartyPayShouldReservePending() {
        when(virtualPackageApi.getPackage(9L)).thenReturn(chainPackage(Money.of(100L), 5L, 0L));

        OrderPayReq result = blockchainPackageService.supplierPurchaseBlockchainPackage(
                purchaseReq(PaymentEnum.PayType.WX));

        ArgumentCaptor<PackagePurchaseRecordReq> captor = ArgumentCaptor.forClass(PackagePurchaseRecordReq.class);
        verify(packagePurchaseRecordDomain).reserve(captor.capture());
        PackagePurchaseRecordReq record = captor.getValue();
        assertEquals(PackageEnum.Type.BLOCKCHAIN, record.getPackageType());
        assertEquals(result.getOrderNo(), record.getPurchaseNo());
        BlockchainPackageOrderInfo orderInfo = JSONUtil.toBean(result.getOrderInfo(),
                BlockchainPackageOrderInfo.class);
        assertEquals(record.getPurchaseNo(), orderInfo.getPurchaseNo());
        verify(packagePurchaseRecordDomain, never()).recordSuccess(any());
    }

    @Test
    @DisplayName("达到限购: 拒绝下单")
    void limitReachedShouldReject() {
        VirtualPackageFacadeVO chainPackage = chainPackage(Money.of(100L), 5L, 0L);
        chainPackage.setPurchaseLimit(1);
        chainPackage.setLimitDimension(PackageEnum.LimitDimension.ACCOUNT_PACKAGE);
        when(virtualPackageApi.getPackage(9L)).thenReturn(chainPackage);
        when(packagePurchaseRecordDomain.countPurchased(ACCOUNT_ID, PurseEnum.User.SUPPLIER, List.of(9L)))
                .thenReturn(1L);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> blockchainPackageService.supplierPurchaseBlockchainPackage(
                        purchaseReq(PaymentEnum.PayType.MARKETING)));

        assertTrue(exception.equalsCode(PackageErrorCode.PACKAGE_PURCHASE_LIMIT_EXCEEDED));
        verify(paymentDomain, never()).saveOrderPayRecord(any(), any());
    }

    private BlockchainPackagePurchaseReq purchaseReq(PaymentEnum.PayType payType) {
        BlockchainPackagePurchaseReq req = new BlockchainPackagePurchaseReq();
        req.setAccountId(ACCOUNT_ID);
        req.setPackageId(9L);
        req.setPayType(payType);
        return req;
    }

    private VirtualPackageFacadeVO chainPackage(Money price, Long baseQuota, Long giftQuota) {
        VirtualPackageFacadeVO chainPackage = new VirtualPackageFacadeVO();
        chainPackage.setId(9L);
        chainPackage.setPackageName("上链包");
        chainPackage.setPackageType(PackageEnum.Type.BLOCKCHAIN);
        chainPackage.setPackagePrice(price);
        chainPackage.setBaseQuota(baseQuota);
        chainPackage.setGiftQuota(giftQuota);
        chainPackage.setState(CommonEnum.YesOrNo.YES);
        chainPackage.setSaleScope(List.of(AccountEnum.Identity.SUPPLIER));
        return chainPackage;
    }

    private PackagePurchaseRecordReq captureRecordSuccess() {
        ArgumentCaptor<PackagePurchaseRecordReq> captor = ArgumentCaptor.forClass(PackagePurchaseRecordReq.class);
        verify(packagePurchaseRecordDomain).recordSuccess(captor.capture());
        return captor.getValue();
    }

    private BlockchainPackageOrderInfo orderInfo() {
        BlockchainPackageOrderInfo orderInfo = new BlockchainPackageOrderInfo();
        orderInfo.setPackageId(9L);
        orderInfo.setPackageName("上链包");
        orderInfo.setBaseQuota(5L);
        orderInfo.setGiftQuota(2L);
        return orderInfo;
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
