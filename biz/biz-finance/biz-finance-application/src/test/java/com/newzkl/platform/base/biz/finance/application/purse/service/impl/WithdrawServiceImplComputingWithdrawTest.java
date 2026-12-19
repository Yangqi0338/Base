package com.newzkl.platform.base.biz.finance.application.purse.service.impl;

import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.AccountPurseConfigRepository;
import com.newzkl.platform.base.biz.finance.domain.cci.service.CciIncomeDomain;
import com.newzkl.platform.base.biz.finance.domain.hf.HuiFuMethod;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.WithdrawDomain;
import com.newzkl.platform.base.biz.finance.model.pay.res.huifu.HuiFuRollOutRes;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.RollOutApplyAuditReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.RollOutApplyReq;
import com.newzkl.platform.base.biz.finance.model.purse.vo.RollOutApplyVO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@code WithdrawServiceImpl} 算力提现拦截测试
 *
 * <p>锁定口径: 算力仅用于 AI 消耗, 转出申请与审核出款都必须拒绝 COMPUTING 科目;
 * 其他科目保持原有流程, 审核拒绝仍退还算力。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("算力钱包提现拦截")
class WithdrawServiceImplComputingWithdrawTest {

    /**
     * 算力账户不可提现错误码
     */
    private static final int COMPUTING_WITHDRAW_NOT_ALLOWED = 2403;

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
    @Mock
    private CciIncomeDomain cciIncomeDomain;

    private WithdrawServiceImpl withdrawService;

    @BeforeEach
    void setUp() {
        withdrawService = new WithdrawServiceImpl(withdrawDomain, accountPurseService,
                accountPurseConfigRepository, accountApi, dictApi, cciIncomeDomain);
    }

    @Test
    @DisplayName("转出申请: 算力科目直接拒绝, 不扣款不落申请")
    void rollOutApplyShouldRejectComputingPurse() {
        RollOutApplyReq req = buildApplyReq(PurseEnum.Type.COMPUTING);
        lenient().when(accountApi.limitAmount(any())).thenReturn(0);

        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(1001L);

            BusinessException exception = assertThrows(BusinessException.class,
                    () -> withdrawService.rollOutApply(req));

            assertEquals(COMPUTING_WITHDRAW_NOT_ALLOWED, exception.getCode());
            verifyNoInteractions(accountPurseService, withdrawDomain, accountPurseConfigRepository);
        }
    }

    @Test
    @DisplayName("转出申请: 收益账户不受影响, 保持扣款与落申请")
    void rollOutApplyShouldAllowSupplierIncome() {
        RollOutApplyReq req = buildApplyReq(PurseEnum.Type.SUPPLIER_INCOME);
        when(accountApi.limitAmount(1001L)).thenReturn(0);

        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(1001L);

            withdrawService.rollOutApply(req);
        }

        ArgumentCaptor<AccountPurseAlterRecordReq[]> captor =
                ArgumentCaptor.forClass(AccountPurseAlterRecordReq[].class);
        verify(accountPurseService).subAmount(captor.capture());
        assertEquals(PurseEnum.Type.SUPPLIER_INCOME, captor.getValue()[0].getPurseType());
        assertEquals(PurseEnum.User.SUPPLIER, captor.getValue()[0].getAccountType());
        verify(withdrawDomain).rollOutApply(req);
    }

    @Test
    @DisplayName("审核出款: 存量算力申请禁止调用汇付出款")
    void rollOutApplyAuditShouldBlockComputingPayout() {
        RollOutApplyAuditReq req = buildAuditReq(AuditEnum.State.SUCCESS);
        when(withdrawDomain.rollOutApplyAudit(req)).thenReturn(true);
        when(withdrawDomain.rollOutApplyDetail(1L)).thenReturn(buildComputingApplyVO());

        try (MockedStatic<HuiFuMethod> huiFu = Mockito.mockStatic(HuiFuMethod.class)) {
            huiFu.when(() -> HuiFuMethod.rollOut(any())).thenReturn(mock(HuiFuRollOutRes.class));

            BusinessException exception = assertThrows(BusinessException.class,
                    () -> withdrawService.rollOutApplyAudit(req));

            assertEquals(COMPUTING_WITHDRAW_NOT_ALLOWED, exception.getCode());
            huiFu.verify(() -> HuiFuMethod.rollOut(any()), never());
            verify(accountPurseService, never()).refundAddAmount(any(AccountPurseAlterRecordReq[].class));
        }
    }

    @Test
    @DisplayName("审核拒绝: 算力申请仍退还算力且不出款")
    void rollOutApplyAuditShouldRefundComputingOnReject() {
        RollOutApplyAuditReq req = buildAuditReq(AuditEnum.State.FAIL);
        when(withdrawDomain.rollOutApplyAudit(req)).thenReturn(true);
        when(withdrawDomain.rollOutApplyDetail(1L)).thenReturn(buildComputingApplyVO());

        try (MockedStatic<HuiFuMethod> huiFu = Mockito.mockStatic(HuiFuMethod.class)) {
            withdrawService.rollOutApplyAudit(req);

            huiFu.verify(() -> HuiFuMethod.rollOut(any()), never());
        }

        ArgumentCaptor<AccountPurseAlterRecordReq[]> captor =
                ArgumentCaptor.forClass(AccountPurseAlterRecordReq[].class);
        verify(accountPurseService).refundAddAmount(captor.capture());
        assertEquals(PurseEnum.Type.COMPUTING, captor.getValue()[0].getPurseType());
        assertEquals(PurseEnum.AlterType.ROLL_OUT_REFUSE, captor.getValue()[0].getAlterType());
    }

    private static RollOutApplyReq buildApplyReq(PurseEnum.Type purseType) {
        RollOutApplyReq req = new RollOutApplyReq();
        req.setAccountType(PurseEnum.User.SUPPLIER);
        req.setPurseType(purseType);
        req.setAmount(Money.of(700L));
        req.setTripartiteAccountId("hf-1001");
        return req;
    }

    private static RollOutApplyAuditReq buildAuditReq(AuditEnum.State auditState) {
        RollOutApplyAuditReq req = new RollOutApplyAuditReq();
        req.setRollOutApplyId(1L);
        req.setAuditSate(auditState);
        return req;
    }

    private static RollOutApplyVO buildComputingApplyVO() {
        RollOutApplyVO vo = new RollOutApplyVO();
        vo.setId(1L);
        vo.setCreatorId(1001L);
        vo.setAccountType(PurseEnum.User.SUPPLIER);
        vo.setPurseType(PurseEnum.Type.COMPUTING);
        vo.setApplyAmount(Money.of(700L));
        vo.setTripartiteAccountId("hf-1001");
        return vo;
    }
}
