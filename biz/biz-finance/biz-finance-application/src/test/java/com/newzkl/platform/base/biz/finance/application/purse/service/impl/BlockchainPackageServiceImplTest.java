package com.newzkl.platform.base.biz.finance.application.purse.service.impl;

import com.newzkl.platform.base.biz.finance.domain.adapt.api.VirtualPackageApi;
import com.newzkl.platform.base.biz.finance.domain.pay.service.PaymentDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.model.pay.res.BlockchainPackageOrderInfo;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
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
import static org.mockito.ArgumentMatchers.any;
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

    private BlockchainPackageServiceImpl blockchainPackageService;

    @BeforeEach
    void setUp() {
        blockchainPackageService = new BlockchainPackageServiceImpl(accountPurseDomain, paymentDomain,
                virtualPackageApi);
        when(accountPurseDomain.queryAccountPurse(any())).thenReturn(List.of(new AccountPurseVO()));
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
