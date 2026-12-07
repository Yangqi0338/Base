package com.newzkl.platform.base.biz.finance.application.purse.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.AccountPurseConfigRepository;
import com.newzkl.platform.base.biz.finance.domain.hf.HuiFuMethod;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.WithdrawDomain;
import com.newzkl.platform.base.biz.finance.model.pay.req.huifu.HuiFuRollOutReq;
import com.newzkl.platform.base.biz.finance.model.pay.res.huifu.HuiFuRollOutRes;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.RollOutApplyAuditReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.RollOutApplyReq;
import com.newzkl.platform.base.biz.finance.model.purse.vo.RollOutApplyVO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.ChannelConfigVO;
import com.newzkl.platform.base.common.ddd.facade.CciActivityConfigVO;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@code WithdrawServiceImpl} 会员余额提现测试
 *
 * <p>锁定口径: 会员(MEMBER+BALANCE)与渠道商共用同一套提现规则配置(CHANNEL_CONFIG),
 * 校验项与手续费折算一致; 审核出款余额/CCI 走线下 (不调汇付直接置已到账),
 * 渠道商 GOODS_INCOME 维持汇付全额打款; 审核拒绝全额退回。</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("会员余额提现")
class WithdrawServiceImplMemberWithdrawTest {

    /**
     * 小于最小提现金额错误码
     */
    private static final int LESS_THAN_MINIMUM_WITHDRAWAL_AMOUNT = 4001;

    /**
     * 大于单日提现最高金额错误码
     */
    private static final int GREATER_THAN_MAXIMUM_DAILY_WITHDRAWAL_AMOUNT = 4002;

    @Mock
    private WithdrawDomain withdrawDomain;
    @Mock
    private AccountPurseDomain accountPurseService;
    @Mock
    private AccountPurseConfigRepository accountPurseConfigRepository;
    @Mock
    private AccountApi accountApi;
    @Mock
    private DictApi dictApi;

    private WithdrawServiceImpl withdrawService;

    @BeforeEach
    void setUp() {
        withdrawService = new WithdrawServiceImpl(withdrawDomain, accountPurseService,
                accountPurseConfigRepository, accountApi, dictApi);
    }

    @Test
    @DisplayName("转出申请: 会员低于最小提现金额被拦截, 不扣款不落申请")
    void memberApplyShouldRejectBelowMinimum() {
        RollOutApplyReq req = buildMemberApplyReq(Money.of(100L));
        mockWithdrawSwitchOn();
        when(accountPurseConfigRepository.defaultChannelConfig()).thenReturn(buildConfig(
                Money.of(1000L), Money.of(100000L), 15L));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> withdrawService.rollOutApply(req));

        assertEquals(LESS_THAN_MINIMUM_WITHDRAWAL_AMOUNT, exception.getCode());
        verifyNoInteractions(accountPurseService, withdrawDomain);
    }

    @Test
    @DisplayName("转出申请: 会员当日累计超单日限额被拦截, 不扣款不落申请")
    void memberApplyShouldRejectOverDailyLimit() {
        RollOutApplyReq req = buildMemberApplyReq(Money.of(1000L));
        mockWithdrawSwitchOn();
        when(accountPurseConfigRepository.defaultChannelConfig()).thenReturn(buildConfig(
                Money.of(100L), Money.of(500L), 15L));
        when(withdrawDomain.queryRollOutApplyPage(any())).thenReturn(pageOf(buildApplyVO(
                PurseEnum.User.MEMBER, PurseEnum.Type.BALANCE, Money.of(1000L))));

        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(1001L);

            BusinessException exception = assertThrows(BusinessException.class,
                    () -> withdrawService.rollOutApply(req));
            assertEquals(GREATER_THAN_MAXIMUM_DAILY_WITHDRAWAL_AMOUNT, exception.getCode());
        }

        verify(accountPurseService, never()).subAmount(any());
        verify(withdrawDomain, never()).rollOutApply(any());
    }

    @Test
    @DisplayName("转出申请: 会员正常申请, 手续费按共用规则折算并扣款落申请")
    void memberApplyShouldFillHandlingFeeAndApply() {
        RollOutApplyReq req = buildMemberApplyReq(Money.of(10000L));
        mockWithdrawSwitchOn();
        when(accountPurseConfigRepository.defaultChannelConfig()).thenReturn(buildConfig(
                Money.of(100L), Money.of(100000L), 15L));
        when(withdrawDomain.queryRollOutApplyPage(any())).thenReturn(new Page<>());

        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(1001L);

            withdrawService.rollOutApply(req);
        }

        assertEquals(req.getAmount().multiply(15L).divide(10L).getCent(), req.getHandlingFee().getCent());
        verify(accountPurseService).subAmount(any());
        verify(withdrawDomain).rollOutApply(req);
    }

    @Test
    @DisplayName("转出申请: 渠道商回归, 手续费折算口径不变")
    void channelApplyShouldKeepFeeRule() {
        RollOutApplyReq req = buildChannelApplyReq(Money.of(10000L));
        when(accountPurseConfigRepository.defaultChannelConfig()).thenReturn(buildConfig(
                Money.of(100L), Money.of(100000L), 15L));
        when(withdrawDomain.queryRollOutApplyPage(any())).thenReturn(new Page<>());

        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(1001L);

            withdrawService.rollOutApply(req);
        }

        assertEquals(req.getAmount().multiply(15L).divide(10L).getCent(), req.getHandlingFee().getCent());
        verify(accountPurseService).subAmount(any());
    }

    @Test
    @DisplayName("转出申请: 会员提现开关未开被拦截, 不扣款不落申请")
    void memberApplyShouldRejectWhenWithdrawSwitchClosed() {
        RollOutApplyReq req = buildMemberApplyReq(Money.of(10000L));
        mockWithdrawSwitchOff();

        assertThrows(BusinessException.class, () -> withdrawService.rollOutApply(req));
        verifyNoInteractions(accountPurseService, withdrawDomain);
    }

    @Test
    @DisplayName("审核出款: 会员余额审核通过走线下, 不调汇付直接置已到账")
    void memberBalanceAuditShouldSkipHuifuAndMarkArrived() {
        RollOutApplyAuditReq req = buildAuditReq(AuditEnum.State.SUCCESS);
        when(withdrawDomain.rollOutApplyAudit(req)).thenReturn(true);
        when(withdrawDomain.rollOutApplyDetail(1L)).thenReturn(buildApplyVO(
                PurseEnum.User.MEMBER, PurseEnum.Type.BALANCE, Money.of(10000L), Money.of(1000L)));

        try (MockedStatic<HuiFuMethod> huiFu = Mockito.mockStatic(HuiFuMethod.class)) {
            withdrawService.rollOutApplyAudit(req);

            huiFu.verify(() -> HuiFuMethod.rollOut(any()), never());
        }

        verify(withdrawDomain).alterRollOutTripartiteState(1L, CommonEnum.YesOrNo.YES.getCode(), null);
    }

    @Test
    @DisplayName("审核出款: 会员CCI审核通过走线下, 不调汇付直接置已到账")
    void memberCciAuditShouldSkipHuifuAndMarkArrived() {
        RollOutApplyAuditReq req = buildAuditReq(AuditEnum.State.SUCCESS);
        when(withdrawDomain.rollOutApplyAudit(req)).thenReturn(true);
        when(withdrawDomain.rollOutApplyDetail(1L)).thenReturn(buildApplyVO(
                PurseEnum.User.MEMBER, PurseEnum.Type.CCI, Money.of(10000L)));

        try (MockedStatic<HuiFuMethod> huiFu = Mockito.mockStatic(HuiFuMethod.class)) {
            withdrawService.rollOutApplyAudit(req);

            huiFu.verify(() -> HuiFuMethod.rollOut(any()), never());
        }

        verify(withdrawDomain).alterRollOutTripartiteState(1L, CommonEnum.YesOrNo.YES.getCode(), null);
    }

    @Test
    @DisplayName("审核出款: 渠道商回归, 实付维持申请全额")
    void channelAuditShouldPayoutFullAmount() {
        RollOutApplyAuditReq req = buildAuditReq(AuditEnum.State.SUCCESS);
        when(withdrawDomain.rollOutApplyAudit(req)).thenReturn(true);
        when(withdrawDomain.rollOutApplyDetail(1L)).thenReturn(buildApplyVO(
                PurseEnum.User.CHANNEL, PurseEnum.Type.GOODS_INCOME, Money.of(10000L), Money.of(1000L)));

        try (MockedStatic<HuiFuMethod> huiFu = Mockito.mockStatic(HuiFuMethod.class)) {
            huiFu.when(() -> HuiFuMethod.rollOut(any())).thenReturn(mock(HuiFuRollOutRes.class));

            withdrawService.rollOutApplyAudit(req);

            ArgumentCaptor<HuiFuRollOutReq> captor = ArgumentCaptor.forClass(HuiFuRollOutReq.class);
            huiFu.verify(() -> HuiFuMethod.rollOut(captor.capture()));
            assertEquals(10000L, captor.getValue().getApplyAmount().getCent());
        }
    }

    @Test
    @DisplayName("审核拒绝: 会员申请全额退回余额")
    void memberAuditShouldRefundFullAmountOnReject() {
        RollOutApplyAuditReq req = buildAuditReq(AuditEnum.State.FAIL);
        when(withdrawDomain.rollOutApplyAudit(req)).thenReturn(true);
        when(withdrawDomain.rollOutApplyDetail(1L)).thenReturn(buildApplyVO(
                PurseEnum.User.MEMBER, PurseEnum.Type.BALANCE, Money.of(10000L), Money.of(1000L)));

        try (MockedStatic<HuiFuMethod> huiFu = Mockito.mockStatic(HuiFuMethod.class)) {
            withdrawService.rollOutApplyAudit(req);

            huiFu.verify(() -> HuiFuMethod.rollOut(any()), never());
        }

        ArgumentCaptor<AccountPurseAlterRecordReq[]> captor =
                ArgumentCaptor.forClass(AccountPurseAlterRecordReq[].class);
        verify(accountPurseService).refundAddAmount(captor.capture());
        assertEquals(Money.of(10000L).getCent(), captor.getValue()[0].getAmount().getCent());
        assertEquals(PurseEnum.AlterType.ROLL_OUT_REFUSE, captor.getValue()[0].getAlterType());
    }

    /**
     * 字典返回余额提现开关开启的配置
     */
    private void mockWithdrawSwitchOn() {
        CciActivityConfigVO config = new CciActivityConfigVO();
        CciActivityConfigVO.WithdrawSettings settings = new CciActivityConfigVO.WithdrawSettings();
        settings.setBalanceWithdraw(true);
        settings.setCciWithdraw(true);
        config.setWithdrawSettings(settings);
        when(dictApi.queryCciActivityConfig()).thenReturn(config);
    }

    /**
     * 字典返回余额提现开关关闭的配置
     */
    private void mockWithdrawSwitchOff() {
        CciActivityConfigVO config = new CciActivityConfigVO();
        CciActivityConfigVO.WithdrawSettings settings = new CciActivityConfigVO.WithdrawSettings();
        settings.setBalanceWithdraw(false);
        settings.setCciWithdraw(false);
        config.setWithdrawSettings(settings);
        when(dictApi.queryCciActivityConfig()).thenReturn(config);
    }

    private static RollOutApplyReq buildMemberApplyReq(Money amount) {
        RollOutApplyReq req = new RollOutApplyReq();
        req.setAccountType(PurseEnum.User.MEMBER);
        req.setPurseType(PurseEnum.Type.BALANCE);
        req.setAmount(amount);
        req.setTripartiteAccountId("hf-1001");
        return req;
    }

    private static RollOutApplyReq buildChannelApplyReq(Money amount) {
        RollOutApplyReq req = new RollOutApplyReq();
        req.setAccountType(PurseEnum.User.CHANNEL);
        req.setPurseType(PurseEnum.Type.GOODS_INCOME);
        req.setAmount(amount);
        req.setTripartiteAccountId("hf-1001");
        return req;
    }

    private static RollOutApplyAuditReq buildAuditReq(AuditEnum.State auditState) {
        RollOutApplyAuditReq req = new RollOutApplyAuditReq();
        req.setRollOutApplyId(1L);
        req.setAuditSate(auditState);
        return req;
    }

    private static ChannelConfigVO buildConfig(Money minimum, Money maximumDaily, Long withdrawalFee) {
        ChannelConfigVO config = new ChannelConfigVO();
        config.setMinimumWithdrawalAmount(minimum);
        config.setMaximumDailyWithdrawalAmount(maximumDaily);
        config.setWithdrawalFee(withdrawalFee);
        return config;
    }

    private static RollOutApplyVO buildApplyVO(PurseEnum.User accountType, PurseEnum.Type purseType, Money applyAmount) {
        return buildApplyVO(accountType, purseType, applyAmount, null);
    }

    private static RollOutApplyVO buildApplyVO(PurseEnum.User accountType, PurseEnum.Type purseType,
                                               Money applyAmount, Money handlingFee) {
        RollOutApplyVO vo = new RollOutApplyVO();
        vo.setId(1L);
        vo.setCreatorId(1001L);
        vo.setAccountType(accountType);
        vo.setPurseType(purseType);
        vo.setApplyAmount(applyAmount);
        vo.setHandlingFee(handlingFee);
        vo.setTripartiteAccountId("hf-1001");
        return vo;
    }

    private static Page<RollOutApplyVO> pageOf(RollOutApplyVO... records) {
        Page<RollOutApplyVO> page = new Page<>();
        page.setRecords(List.of(records));
        return page;
    }
}
