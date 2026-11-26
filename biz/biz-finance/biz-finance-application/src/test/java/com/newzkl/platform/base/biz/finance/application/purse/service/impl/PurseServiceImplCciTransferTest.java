package com.newzkl.platform.base.biz.finance.application.purse.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.AddAccountPurseReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.CciTransferReq;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseAlterRecordVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.AccountGroupVO;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@code PurseServiceImpl} 会员间 CCI 转赠测试
 *
 * <p>锁定口径: 仅 CCI 科目, 同事务先出后入; 对方须为 C 端会员账户, 出账余额不足拒绝;
 * bizNo 五元组幂等查重, 重复提交跳过; 对方 CCI 科目不在户时兜底补建</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("会员间 CCI 转赠")
class PurseServiceImplCciTransferTest {

    private static final Long SELF_ACCOUNT_ID = 9001L;
    private static final Long TARGET_ACCOUNT_ID = 8001L;
    private static final String BIZ_NO = "TF202611260001";

    @Mock
    private AccountPurseDomain accountPurseService;
    @Mock
    private AccountPurseConfigDomain accountPurseConfigDomain;
    @Mock
    private AccountApi accountApi;

    private PurseServiceImpl purseService;

    @BeforeEach
    void setUp() {
        purseService = new PurseServiceImpl(accountPurseService, accountPurseConfigDomain, accountApi);
    }

    @Test
    @DisplayName("正常转赠: 先出后入, 流水类型=CCI转赠转出/转入, bizNo 落幂等键")
    void transferShouldSubThenAddWithTransferAlterTypes() {
        Money amount = Money.of(500L);
        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(SELF_ACCOUNT_ID);
            mockNoExistingRecord();
            mockTargetIsMember();
            when(accountPurseService.queryAccountPurse(any(AccountPurseQuery.class))).thenAnswer(inv -> {
                AccountPurseQuery q = inv.getArgument(0);
                return TARGET_ACCOUNT_ID.equals(q.getAccountId())
                        ? List.of(purseVO(TARGET_ACCOUNT_ID, Money.of(100L)))
                        : List.of(purseVO(SELF_ACCOUNT_ID, Money.of(10000L)));
            });

            purseService.transferCci(buildReq(amount));

            ArgumentCaptor<AccountPurseAlterRecordReq> outCaptor = ArgumentCaptor.forClass(AccountPurseAlterRecordReq.class);
            verify(accountPurseService).subAmount(outCaptor.capture());
            assertEquals(SELF_ACCOUNT_ID, outCaptor.getValue().getAccountId());
            assertEquals(PurseEnum.User.MEMBER, outCaptor.getValue().getAccountType());
            assertEquals(PurseEnum.Type.CCI, outCaptor.getValue().getPurseType());
            assertEquals(PurseEnum.AlterType.CCI_TRANSFER_OUT, outCaptor.getValue().getAlterType());
            assertEquals(amount, outCaptor.getValue().getAmount());
            assertEquals(BIZ_NO, outCaptor.getValue().getJoinRecordKey());

            ArgumentCaptor<AccountPurseAlterRecordReq> inCaptor = ArgumentCaptor.forClass(AccountPurseAlterRecordReq.class);
            verify(accountPurseService).addAmount(inCaptor.capture());
            assertEquals(TARGET_ACCOUNT_ID, inCaptor.getValue().getAccountId());
            assertEquals(PurseEnum.User.MEMBER, inCaptor.getValue().getAccountType());
            assertEquals(PurseEnum.Type.CCI, inCaptor.getValue().getPurseType());
            assertEquals(PurseEnum.AlterType.CCI_TRANSFER_IN, inCaptor.getValue().getAlterType());
            assertEquals(amount, inCaptor.getValue().getAmount());
            assertEquals(BIZ_NO, inCaptor.getValue().getJoinRecordKey());

            // 对方 CCI 科目在户时无需补建
            verify(accountPurseService, never()).addAccountPurse(any());
        }
    }

    @Test
    @DisplayName("对方 CCI 科目不在户: 入账前兜底补建零余额科目")
    void transferShouldEnsureTargetCciPurseWhenAbsent() {
        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(SELF_ACCOUNT_ID);
            mockNoExistingRecord();
            mockTargetIsMember();
            // 转出方在户余额充足, 对方查无 CCI 科目
            when(accountPurseService.queryAccountPurse(any(AccountPurseQuery.class))).thenAnswer(inv -> {
                AccountPurseQuery q = inv.getArgument(0);
                return TARGET_ACCOUNT_ID.equals(q.getAccountId())
                        ? List.of()
                        : List.of(purseVO(SELF_ACCOUNT_ID, Money.of(10000L)));
            });

            purseService.transferCci(buildReq(Money.of(500L)));

            ArgumentCaptor<List<AddAccountPurseReq>> addCaptor = ArgumentCaptor.forClass(List.class);
            verify(accountPurseService).addAccountPurse(addCaptor.capture());
            AddAccountPurseReq addReq = addCaptor.getValue().getFirst();
            assertEquals(TARGET_ACCOUNT_ID, addReq.getAccountId());
            assertEquals(PurseEnum.User.MEMBER, addReq.getAccountType());
            assertEquals(PurseEnum.Type.CCI, addReq.getPurseType());
        }
    }

    @Test
    @DisplayName("幂等: 同 bizNo 已有转出流水时跳过, 不再动账")
    void transferShouldSkipWhenBizNoAlreadyRecorded() {
        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(SELF_ACCOUNT_ID);
            AccountPurseAlterRecordVO existing = new AccountPurseAlterRecordVO();
            Page<AccountPurseAlterRecordVO> page = new Page<>();
            page.setRecords(List.of(existing));
            when(accountPurseService.queryAccountPurseAlterRecords(any(AccountPurseAlterRecordQuery.class))).thenReturn(page);

            purseService.transferCci(buildReq(Money.of(500L)));

            verify(accountPurseService, never()).subAmount(any(AccountPurseAlterRecordReq.class));
            verify(accountPurseService, never()).addAmount(any(AccountPurseAlterRecordReq.class));
        }
    }

    @Test
    @DisplayName("对方不是会员账户: 直接拒绝, 不动账")
    void transferShouldRejectNonMemberTarget() {
        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(SELF_ACCOUNT_ID);
            mockNoExistingRecord();
            when(accountApi.account(eq(AccountEnum.Client.USER), eq(TARGET_ACCOUNT_ID))).thenReturn(null);

            assertThrows(BusinessException.class, () -> purseService.transferCci(buildReq(Money.of(500L))));
            verify(accountPurseService, never()).subAmount(any(AccountPurseAlterRecordReq.class));
            verify(accountPurseService, never()).addAmount(any(AccountPurseAlterRecordReq.class));
        }
    }

    @Test
    @DisplayName("余额不足: 预检拒绝, 不动账")
    void transferShouldRejectInsufficientBalance() {
        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(SELF_ACCOUNT_ID);
            mockNoExistingRecord();
            mockTargetIsMember();
            mockPurseBalance(SELF_ACCOUNT_ID, Money.of(100L));

            assertThrows(BusinessException.class, () -> purseService.transferCci(buildReq(Money.of(500L))));
            verify(accountPurseService, never()).subAmount(any(AccountPurseAlterRecordReq.class));
            verify(accountPurseService, never()).addAmount(any(AccountPurseAlterRecordReq.class));
        }
    }

    @Test
    @DisplayName("转给自己: 直接拒绝, 不动账")
    void transferShouldRejectSelfTransfer() {
        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(SELF_ACCOUNT_ID);
            CciTransferReq req = buildReq(Money.of(500L));
            req.setTargetAccountId(SELF_ACCOUNT_ID);

            assertThrows(BusinessException.class, () -> purseService.transferCci(req));
            verifyNoInteractions(accountPurseService);
        }
    }

    @Test
    @DisplayName("金额为0: 直接拒绝, 不动账")
    void transferShouldRejectZeroAmount() {
        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(SELF_ACCOUNT_ID);
            CciTransferReq req = buildReq(Money.ZERO);

            assertThrows(BusinessException.class, () -> purseService.transferCci(req));
            verifyNoInteractions(accountPurseService);
        }
    }

    private CciTransferReq buildReq(Money amount) {
        CciTransferReq req = new CciTransferReq();
        req.setTargetAccountId(TARGET_ACCOUNT_ID);
        req.setAmount(amount);
        req.setBizNo(BIZ_NO);
        return req;
    }

    private void mockNoExistingRecord() {
        when(accountPurseService.queryAccountPurseAlterRecords(any(AccountPurseAlterRecordQuery.class)))
                .thenReturn(new Page<>());
    }

    private void mockTargetIsMember() {
        when(accountApi.account(eq(AccountEnum.Client.USER), eq(TARGET_ACCOUNT_ID))).thenReturn(new AccountGroupVO());
    }

    /**
     * 按入参 accountId 指向的科目余额 stub 查户结果
     *
     * @param accountId 账号ID
     * @param balance   CCI 科目余额
     */
    private void mockPurseBalance(Long accountId, Money balance) {
        when(accountPurseService.queryAccountPurse(any(AccountPurseQuery.class))).thenReturn(List.of(purseVO(accountId, balance)));
    }

    /**
     * 构造指定账号的 CCI 科目在户行
     *
     * @param accountId 账号ID
     * @param balance   CCI 科目余额
     * @return 在户钱包行
     */
    private AccountPurseVO purseVO(Long accountId, Money balance) {
        AccountPurseVO purse = new AccountPurseVO();
        purse.setAccountId(accountId);
        purse.setAccountType(PurseEnum.User.MEMBER);
        purse.setPurseType(PurseEnum.Type.CCI);
        purse.setAmount(balance);
        return purse;
    }
}
