package com.newzkl.platform.base.biz.finance.application.purse.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.finance.domain.cci.service.CciIncomeDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.model.cci.req.CciWithdrawReq;
import com.newzkl.platform.base.biz.finance.model.cci.res.CciWithdrawRes;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.CciCoinWithdrawReq;
import com.newzkl.platform.base.biz.finance.model.purse.res.CciCoinWithdrawRes;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseAlterRecordVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@code PurseServiceImpl} CCI币提现到金豆测试
 *
 * <p>锁定口径: 提现开关未开拒绝; bizNo 五元组查重, 重复提交跳过; CCI币余额不足拒绝;
 * 同事务先出账 CCI 币再入账金豆; 领域换算失败整体回滚不产生动账</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("CCI币提现到金豆")
class PurseServiceImplCciCoinWithdrawTest {

    private static final Long SELF_ACCOUNT_ID = 9001L;
    private static final String BIZ_NO = "CW202612070001";

    @Mock
    private AccountPurseDomain accountPurseService;
    @Mock
    private AccountPurseConfigDomain accountPurseConfigDomain;
    @Mock
    private AccountApi accountApi;
    @Mock
    private DictApi dictApi;
    @Mock
    private CciIncomeDomain cciIncomeDomain;

    private PurseServiceImpl purseService;

    @BeforeEach
    void setUp() {
        purseService = new PurseServiceImpl(accountPurseService, accountPurseConfigDomain, accountApi, dictApi,
                cciIncomeDomain);
    }

    private CciCoinWithdrawReq req(String quantity) {
        CciCoinWithdrawReq req = new CciCoinWithdrawReq();
        req.setQuantity(new BigDecimal(quantity));
        req.setBizNo(BIZ_NO);
        return req;
    }

    private CciWithdrawRes domainRes() {
        CciWithdrawRes res = new CciWithdrawRes();
        res.setQuantity(new BigDecimal("1000"));
        res.setUnitPrice(new BigDecimal("0.10000000"));
        res.setGrossAmount(Money.of(10000L));
        res.setFeeAmount(Money.of(100L));
        res.setCreditedAmount(Money.of(9900L));
        res.setNewUnitPrice(new BigDecimal("0.10000000"));
        return res;
    }

    private void mockNoExistingRecord() {
        when(accountPurseService.queryAccountPurseAlterRecords(any(AccountPurseAlterRecordQuery.class)))
                .thenReturn(new Page<>());
    }

    private void mockCciCoinBalance(Money amount) {
        AccountPurseVO purse = new AccountPurseVO();
        purse.setAccountId(SELF_ACCOUNT_ID);
        purse.setAccountType(PurseEnum.User.MEMBER);
        purse.setPurseType(PurseEnum.Type.CCI_COIN);
        purse.setAmount(amount);
        when(accountPurseService.queryAccountPurse(any(AccountPurseQuery.class))).thenReturn(List.of(purse));
    }

    @Test
    @DisplayName("正常提现: 先出账 CCI币再入账金豆, 同 bizNo 同动账类型")
    void withdrawShouldSubCciCoinThenAddBalance() {
        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(SELF_ACCOUNT_ID);
            when(dictApi.cciCoinWithdrawEnabled()).thenReturn(true);
            mockNoExistingRecord();
            mockCciCoinBalance(Money.of("2000"));
            when(cciIncomeDomain.withdraw(any(CciWithdrawReq.class))).thenReturn(domainRes());

            CciCoinWithdrawRes res = purseService.cciCoinWithdraw(req("1000"));

            assertNotNull(res);
            assertEquals(9900L, res.getCreditedAmount().getCent());

            ArgumentCaptor<AccountPurseAlterRecordReq> outCaptor =
                    ArgumentCaptor.forClass(AccountPurseAlterRecordReq.class);
            ArgumentCaptor<AccountPurseAlterRecordReq> inCaptor =
                    ArgumentCaptor.forClass(AccountPurseAlterRecordReq.class);
            InOrder inOrder = inOrder(accountPurseService, cciIncomeDomain);
            inOrder.verify(cciIncomeDomain).withdraw(any(CciWithdrawReq.class));
            inOrder.verify(accountPurseService).subAmount(outCaptor.capture());
            inOrder.verify(accountPurseService).addAmount(inCaptor.capture());

            assertEquals(SELF_ACCOUNT_ID, outCaptor.getValue().getAccountId());
            assertEquals(PurseEnum.User.MEMBER, outCaptor.getValue().getAccountType());
            assertEquals(PurseEnum.Type.CCI_COIN, outCaptor.getValue().getPurseType());
            assertEquals(PurseEnum.AlterType.CCI_COIN_WITHDRAW, outCaptor.getValue().getAlterType());
            assertEquals(100_000L, outCaptor.getValue().getAmount().getCent());
            assertEquals(BIZ_NO, outCaptor.getValue().getJoinRecordKey());

            assertEquals(PurseEnum.Type.BALANCE, inCaptor.getValue().getPurseType());
            assertEquals(PurseEnum.AlterType.CCI_COIN_WITHDRAW, inCaptor.getValue().getAlterType());
            assertEquals(9900L, inCaptor.getValue().getAmount().getCent());
            assertEquals(BIZ_NO, inCaptor.getValue().getJoinRecordKey());

            ArgumentCaptor<CciWithdrawReq> domainCaptor = ArgumentCaptor.forClass(CciWithdrawReq.class);
            verify(cciIncomeDomain).withdraw(domainCaptor.capture());
            assertEquals(BIZ_NO, domainCaptor.getValue().getBizNo());
            assertEquals(0, new BigDecimal("1000").compareTo(domainCaptor.getValue().getQuantity()));
        }
    }

    @Test
    @DisplayName("提现开关未开放: 直接拒绝, 不动账")
    void withdrawShouldRejectWhenSwitchClosed() {
        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(SELF_ACCOUNT_ID);
            when(dictApi.cciCoinWithdrawEnabled()).thenReturn(false);

            assertThrows(BusinessException.class, () -> purseService.cciCoinWithdraw(req("1000")));

            verifyNoInteractions(accountPurseService);
            verify(cciIncomeDomain, never()).withdraw(any(CciWithdrawReq.class));
        }
    }

    @Test
    @DisplayName("幂等: 同 bizNo 已有出账流水时跳过, 不再动账")
    void withdrawShouldSkipWhenBizNoAlreadyRecorded() {
        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(SELF_ACCOUNT_ID);
            when(dictApi.cciCoinWithdrawEnabled()).thenReturn(true);
            Page<AccountPurseAlterRecordVO> page = new Page<>();
            page.setRecords(List.of(new AccountPurseAlterRecordVO()));
            when(accountPurseService.queryAccountPurseAlterRecords(any(AccountPurseAlterRecordQuery.class)))
                    .thenReturn(page);

            CciCoinWithdrawRes res = purseService.cciCoinWithdraw(req("1000"));

            assertNull(res);
            verify(accountPurseService, never()).subAmount(any(AccountPurseAlterRecordReq.class));
            verify(accountPurseService, never()).addAmount(any(AccountPurseAlterRecordReq.class));
            verify(cciIncomeDomain, never()).withdraw(any(CciWithdrawReq.class));
        }
    }

    @Test
    @DisplayName("CCI币余额不足: 预检拒绝, 不动账")
    void withdrawShouldRejectInsufficientCciCoin() {
        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(SELF_ACCOUNT_ID);
            when(dictApi.cciCoinWithdrawEnabled()).thenReturn(true);
            mockNoExistingRecord();
            mockCciCoinBalance(Money.of("500"));

            assertThrows(BusinessException.class, () -> purseService.cciCoinWithdraw(req("1000")));

            verify(accountPurseService, never()).subAmount(any(AccountPurseAlterRecordReq.class));
            verify(accountPurseService, never()).addAmount(any(AccountPurseAlterRecordReq.class));
            verify(cciIncomeDomain, never()).withdraw(any(CciWithdrawReq.class));
        }
    }

    @Test
    @DisplayName("领域换算失败: 异常上抛, 不产生动账")
    void withdrawShouldNotMovePurseWhenDomainFails() {
        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(SELF_ACCOUNT_ID);
            when(dictApi.cciCoinWithdrawEnabled()).thenReturn(true);
            mockNoExistingRecord();
            mockCciCoinBalance(Money.of("2000"));
            when(cciIncomeDomain.withdraw(any(CciWithdrawReq.class)))
                    .thenThrow(new IllegalStateException("db down"));

            assertThrows(IllegalStateException.class, () -> purseService.cciCoinWithdraw(req("1000")));

            verify(accountPurseService, never()).subAmount(any(AccountPurseAlterRecordReq.class));
            verify(accountPurseService, never()).addAmount(any(AccountPurseAlterRecordReq.class));
        }
    }

    @Test
    @DisplayName("幂等键为空: 参数拒绝, 不动账")
    void withdrawShouldRejectBlankBizNo() {
        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(SELF_ACCOUNT_ID);
            when(dictApi.cciCoinWithdrawEnabled()).thenReturn(true);
            CciCoinWithdrawReq req = req("1000");
            req.setBizNo(" ");

            assertThrows(BusinessException.class, () -> purseService.cciCoinWithdraw(req));

            verifyNoInteractions(accountPurseService);
            verify(cciIncomeDomain, never()).withdraw(any(CciWithdrawReq.class));
        }
    }
}
