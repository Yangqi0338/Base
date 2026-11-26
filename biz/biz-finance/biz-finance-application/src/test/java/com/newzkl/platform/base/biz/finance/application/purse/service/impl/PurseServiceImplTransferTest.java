package com.newzkl.platform.base.biz.finance.application.purse.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.AddAccountPurseReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.PurseTransferReq;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseAlterRecordVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.AccountGroupVO;
import com.newzkl.platform.base.common.ddd.facade.CciActivityConfigVO;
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
 * {@code PurseServiceImpl} 会员间钱包转赠测试 (余额/CCI)
 *
 * <p>锁定口径: 仅余额/CCI 科目, 转赠开关未开拒绝, 同事务先出后入; 对方须为 C 端会员账户,
 * 出账余额不足拒绝; bizNo 五元组幂等查重, 重复提交跳过; 对方科目不在户时兜底补建</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("会员间钱包转赠")
class PurseServiceImplTransferTest {

    private static final Long SELF_ACCOUNT_ID = 9001L;
    private static final Long TARGET_ACCOUNT_ID = 8001L;
    private static final String BIZ_NO = "TF202611260001";

    @Mock
    private AccountPurseDomain accountPurseService;
    @Mock
    private AccountPurseConfigDomain accountPurseConfigDomain;
    @Mock
    private AccountApi accountApi;
    @Mock
    private DictApi dictApi;

    private PurseServiceImpl purseService;

    @BeforeEach
    void setUp() {
        purseService = new PurseServiceImpl(accountPurseService, accountPurseConfigDomain, accountApi, dictApi);
    }

    @Test
    @DisplayName("CCI正常转赠: 先出后入, 流水类型=CCI转赠转出/转入, bizNo 落幂等键")
    void transferShouldSubThenAddWithCciTransferAlterTypes() {
        Money amount = Money.of(500L);
        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(SELF_ACCOUNT_ID);
            mockTransferSwitchOn(PurseEnum.Type.CCI);
            mockNoExistingRecord();
            mockTargetIsMember();
            when(accountPurseService.queryAccountPurse(any(AccountPurseQuery.class))).thenAnswer(inv -> {
                AccountPurseQuery q = inv.getArgument(0);
                return TARGET_ACCOUNT_ID.equals(q.getAccountId())
                        ? List.of(purseVO(TARGET_ACCOUNT_ID, Money.of(100L)))
                        : List.of(purseVO(SELF_ACCOUNT_ID, Money.of(10000L)));
            });

            purseService.transfer(buildReq(PurseEnum.Type.CCI, amount));

            ArgumentCaptor<AccountPurseAlterRecordReq> outCaptor = ArgumentCaptor.forClass(AccountPurseAlterRecordReq.class);
            verify(accountPurseService).subAmount(outCaptor.capture());
            assertEquals(SELF_ACCOUNT_ID, outCaptor.getValue().getAccountId());
            assertEquals(PurseEnum.User.MEMBER, outCaptor.getValue().getAccountType());
            assertEquals(PurseEnum.Type.CCI, outCaptor.getValue().getPurseType());
            assertEquals(PurseEnum.AlterType.TRANSFER_OUT, outCaptor.getValue().getAlterType());
            assertEquals(amount, outCaptor.getValue().getAmount());
            assertEquals(BIZ_NO, outCaptor.getValue().getJoinRecordKey());

            ArgumentCaptor<AccountPurseAlterRecordReq> inCaptor = ArgumentCaptor.forClass(AccountPurseAlterRecordReq.class);
            verify(accountPurseService).addAmount(inCaptor.capture());
            assertEquals(TARGET_ACCOUNT_ID, inCaptor.getValue().getAccountId());
            assertEquals(PurseEnum.User.MEMBER, inCaptor.getValue().getAccountType());
            assertEquals(PurseEnum.Type.CCI, inCaptor.getValue().getPurseType());
            assertEquals(PurseEnum.AlterType.TRANSFER_IN, inCaptor.getValue().getAlterType());
            assertEquals(amount, inCaptor.getValue().getAmount());
            assertEquals(BIZ_NO, inCaptor.getValue().getJoinRecordKey());

            // 对方 CCI 科目在户时无需补建
            verify(accountPurseService, never()).addAccountPurse(any());
        }
    }

    @Test
    @DisplayName("余额正常转赠: 流水类型=余额转赠转出/转入, 科目落 BALANCE")
    void transferShouldSubThenAddWithBalanceTransferAlterTypes() {
        Money amount = Money.of(300L);
        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(SELF_ACCOUNT_ID);
            mockTransferSwitchOn(PurseEnum.Type.BALANCE);
            mockNoExistingRecord();
            mockTargetIsMember();
            when(accountPurseService.queryAccountPurse(any(AccountPurseQuery.class))).thenAnswer(inv -> {
                AccountPurseQuery q = inv.getArgument(0);
                return TARGET_ACCOUNT_ID.equals(q.getAccountId())
                        ? List.of(purseVO(TARGET_ACCOUNT_ID, Money.of(50L)))
                        : List.of(purseVO(SELF_ACCOUNT_ID, Money.of(10000L)));
            });

            purseService.transfer(buildReq(PurseEnum.Type.BALANCE, amount));

            ArgumentCaptor<AccountPurseAlterRecordReq> outCaptor = ArgumentCaptor.forClass(AccountPurseAlterRecordReq.class);
            verify(accountPurseService).subAmount(outCaptor.capture());
            assertEquals(PurseEnum.Type.BALANCE, outCaptor.getValue().getPurseType());
            assertEquals(PurseEnum.AlterType.TRANSFER_OUT, outCaptor.getValue().getAlterType());
            assertEquals(amount, outCaptor.getValue().getAmount());

            ArgumentCaptor<AccountPurseAlterRecordReq> inCaptor = ArgumentCaptor.forClass(AccountPurseAlterRecordReq.class);
            verify(accountPurseService).addAmount(inCaptor.capture());
            assertEquals(PurseEnum.Type.BALANCE, inCaptor.getValue().getPurseType());
            assertEquals(PurseEnum.AlterType.TRANSFER_IN, inCaptor.getValue().getAlterType());
            assertEquals(amount, inCaptor.getValue().getAmount());

            verify(accountPurseService, never()).addAccountPurse(any());
        }
    }

    @Test
    @DisplayName("对方 CCI 科目不在户: 入账前兜底补建零余额科目")
    void transferShouldEnsureTargetPurseWhenAbsent() {
        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(SELF_ACCOUNT_ID);
            mockTransferSwitchOn(PurseEnum.Type.CCI);
            mockNoExistingRecord();
            mockTargetIsMember();
            // 转出方在户余额充足, 对方查无 CCI 科目
            when(accountPurseService.queryAccountPurse(any(AccountPurseQuery.class))).thenAnswer(inv -> {
                AccountPurseQuery q = inv.getArgument(0);
                return TARGET_ACCOUNT_ID.equals(q.getAccountId())
                        ? List.of()
                        : List.of(purseVO(SELF_ACCOUNT_ID, Money.of(10000L)));
            });

            purseService.transfer(buildReq(PurseEnum.Type.CCI, Money.of(500L)));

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
            mockTransferSwitchOn(PurseEnum.Type.CCI);
            AccountPurseAlterRecordVO existing = new AccountPurseAlterRecordVO();
            Page<AccountPurseAlterRecordVO> page = new Page<>();
            page.setRecords(List.of(existing));
            when(accountPurseService.queryAccountPurseAlterRecords(any(AccountPurseAlterRecordQuery.class))).thenReturn(page);

            purseService.transfer(buildReq(PurseEnum.Type.CCI, Money.of(500L)));

            verify(accountPurseService, never()).subAmount(any(AccountPurseAlterRecordReq.class));
            verify(accountPurseService, never()).addAmount(any(AccountPurseAlterRecordReq.class));
        }
    }

    @Test
    @DisplayName("对方不是会员账户: 直接拒绝, 不动账")
    void transferShouldRejectNonMemberTarget() {
        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(SELF_ACCOUNT_ID);
            mockTransferSwitchOn(PurseEnum.Type.CCI);
            mockNoExistingRecord();
            when(accountApi.account(eq(AccountEnum.Client.USER), eq(TARGET_ACCOUNT_ID))).thenReturn(null);

            assertThrows(BusinessException.class, () -> purseService.transfer(buildReq(PurseEnum.Type.CCI, Money.of(500L))));
            verify(accountPurseService, never()).subAmount(any(AccountPurseAlterRecordReq.class));
            verify(accountPurseService, never()).addAmount(any(AccountPurseAlterRecordReq.class));
        }
    }

    @Test
    @DisplayName("余额不足: 预检拒绝, 不动账")
    void transferShouldRejectInsufficientBalance() {
        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(SELF_ACCOUNT_ID);
            mockTransferSwitchOn(PurseEnum.Type.CCI);
            mockNoExistingRecord();
            mockTargetIsMember();
            mockPurseBalance(SELF_ACCOUNT_ID, Money.of(100L));

            assertThrows(BusinessException.class, () -> purseService.transfer(buildReq(PurseEnum.Type.CCI, Money.of(500L))));
            verify(accountPurseService, never()).subAmount(any(AccountPurseAlterRecordReq.class));
            verify(accountPurseService, never()).addAmount(any(AccountPurseAlterRecordReq.class));
        }
    }

    @Test
    @DisplayName("转赠开关未开: 直接拒绝, 不动账")
    void transferShouldRejectWhenTransferSwitchClosed() {
        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(SELF_ACCOUNT_ID);
            mockTransferSwitchOff(PurseEnum.Type.CCI);

            assertThrows(BusinessException.class, () -> purseService.transfer(buildReq(PurseEnum.Type.CCI, Money.of(500L))));
            verify(accountPurseService, never()).subAmount(any(AccountPurseAlterRecordReq.class));
            verify(accountPurseService, never()).addAmount(any(AccountPurseAlterRecordReq.class));
        }
    }

    @Test
    @DisplayName("转赠设置缺失: 视同未开放, 直接拒绝")
    void transferShouldRejectWhenTransferSettingsMissing() {
        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(SELF_ACCOUNT_ID);
            // 字典未配置时返回空配置, 转赠设置为 null
            when(dictApi.queryCciActivityConfig()).thenReturn(new CciActivityConfigVO());

            assertThrows(BusinessException.class, () -> purseService.transfer(buildReq(PurseEnum.Type.BALANCE, Money.of(500L))));
            verifyNoInteractions(accountPurseService);
        }
    }

    @Test
    @DisplayName("科目不在放行范围 (采购金): 直接拒绝, 不动账")
    void transferShouldRejectUnsupportedPurseType() {
        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(SELF_ACCOUNT_ID);

            assertThrows(BusinessException.class,
                    () -> purseService.transfer(buildReq(PurseEnum.Type.PURCHASE, Money.of(500L))));
            verifyNoInteractions(accountPurseService);
        }
    }

    @Test
    @DisplayName("转给自己: 直接拒绝, 不动账")
    void transferShouldRejectSelfTransfer() {
        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(SELF_ACCOUNT_ID);
            PurseTransferReq req = buildReq(PurseEnum.Type.CCI, Money.of(500L));
            req.setTargetAccountId(SELF_ACCOUNT_ID);

            assertThrows(BusinessException.class, () -> purseService.transfer(req));
            verifyNoInteractions(accountPurseService);
        }
    }

    @Test
    @DisplayName("金额为0: 直接拒绝, 不动账")
    void transferShouldRejectZeroAmount() {
        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(SELF_ACCOUNT_ID);
            PurseTransferReq req = buildReq(PurseEnum.Type.CCI, Money.ZERO);

            assertThrows(BusinessException.class, () -> purseService.transfer(req));
            verifyNoInteractions(accountPurseService);
        }
    }

    private PurseTransferReq buildReq(PurseEnum.Type purseType, Money amount) {
        PurseTransferReq req = new PurseTransferReq();
        req.setPurseType(purseType);
        req.setTargetAccountId(TARGET_ACCOUNT_ID);
        req.setAmount(amount);
        req.setBizNo(BIZ_NO);
        return req;
    }

    /**
     * 字典返回指定科目转赠开关开启的配置
     *
     * @param purseType 需放行的转赠科目
     */
    private void mockTransferSwitchOn(PurseEnum.Type purseType) {
        CciActivityConfigVO config = new CciActivityConfigVO();
        CciActivityConfigVO.TransferSettings settings = new CciActivityConfigVO.TransferSettings();
        settings.setBalanceTransfer(purseType == PurseEnum.Type.BALANCE);
        settings.setCciTransfer(purseType == PurseEnum.Type.CCI);
        config.setTransferSettings(settings);
        when(dictApi.queryCciActivityConfig()).thenReturn(config);
    }

    /**
     * 字典返回指定科目转赠开关关闭的配置
     *
     * @param purseType 需关闭的转赠科目
     */
    private void mockTransferSwitchOff(PurseEnum.Type purseType) {
        CciActivityConfigVO config = new CciActivityConfigVO();
        CciActivityConfigVO.TransferSettings settings = new CciActivityConfigVO.TransferSettings();
        settings.setBalanceTransfer(false);
        settings.setCciTransfer(false);
        config.setTransferSettings(settings);
        when(dictApi.queryCciActivityConfig()).thenReturn(config);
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
