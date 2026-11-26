package com.newzkl.platform.base.biz.finance.domain.purse.service.impl;

import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.CciCommissionApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.AccountPurseRepository;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.WithdrawRepository;
import com.newzkl.platform.base.biz.finance.model.assembler.AccountPurseAlterRecordAssembler;
import com.newzkl.platform.base.biz.finance.model.purse.vo.PlatformPurseSummaryVO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

/**
 * 平台钱包账户汇总测试
 *
 * <p>覆盖余额/CCI 科目汇总编排与科目白名单拒绝;
 * 「待入账金额」口径 = 分佣记录表 state=WAIT_ENTRY 金额合计 (经 {@link CciCommissionApi} 跨域读)</p>
 */
@ExtendWith(MockitoExtension.class)
class AccountPurseDomainImplPlatformSummaryTest {

    @Mock
    private AccountPurseRepository accountPurseRepository;
    @Mock
    private AccountPurseAlterRecordAssembler accountPurseAlterRecordAssembler;
    @Mock
    private CciCommissionApi cciCommissionApi;
    @Mock
    private AccountApi accountApi;
    @Mock
    private WithdrawRepository withdrawRepository;

    @Test
    @DisplayName("余额科目汇总: 账户总额取账户表合计, 待入账金额取分佣记录待入账合计")
    void balanceSummaryShouldSumBothSources() {
        when(accountPurseRepository.sumPurseAmount(PurseEnum.Type.BALANCE)).thenReturn(Money.of("100"));
        when(cciCommissionApi.sumPendingCommission(PurseEnum.Type.BALANCE, null)).thenReturn(Money.of("100000"));
        AccountPurseDomainImpl domain = new AccountPurseDomainImpl(accountPurseRepository, accountPurseAlterRecordAssembler, cciCommissionApi, accountApi, withdrawRepository);

        PlatformPurseSummaryVO summary = domain.queryPlatformPurseSummary(PurseEnum.Type.BALANCE);

        assertEquals(PurseEnum.Type.BALANCE, summary.getPurseType());
        assertEquals(100.0, summary.getTotalAmount().getAmount().doubleValue());
        assertEquals(100000.0, summary.getPendingEntryAmount().getAmount().doubleValue());
    }

    @Test
    @DisplayName("CCI 科目汇总: 与余额同一编排, 科目透传")
    void cciSummaryShouldBeAllowed() {
        when(accountPurseRepository.sumPurseAmount(PurseEnum.Type.CCI)).thenReturn(Money.of("50"));
        when(cciCommissionApi.sumPendingCommission(PurseEnum.Type.CCI, null)).thenReturn(Money.of("60"));
        AccountPurseDomainImpl domain = new AccountPurseDomainImpl(accountPurseRepository, accountPurseAlterRecordAssembler, cciCommissionApi, accountApi, withdrawRepository);

        PlatformPurseSummaryVO summary = domain.queryPlatformPurseSummary(PurseEnum.Type.CCI);

        assertEquals(PurseEnum.Type.CCI, summary.getPurseType());
        assertEquals(50.0, summary.getTotalAmount().getAmount().doubleValue());
        assertEquals(60.0, summary.getPendingEntryAmount().getAmount().doubleValue());
    }

    @Test
    @DisplayName("其他科目拒绝: 仅开放余额/CCI, 其余抛参数异常")
    void otherPurseTypesShouldBeRejected() {
        AccountPurseDomainImpl domain = new AccountPurseDomainImpl(accountPurseRepository, accountPurseAlterRecordAssembler, cciCommissionApi, accountApi, withdrawRepository);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> domain.queryPlatformPurseSummary(PurseEnum.Type.TOTAL));

        assertEquals("参数异常:平台钱包汇总仅支持余额与CCI科目", exception.getMessage());
    }
}
