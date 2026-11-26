package com.newzkl.platform.base.biz.finance.domain.purse.service.impl;

import com.newzkl.platform.base.biz.finance.domain.adapt.api.CciCommissionApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.AccountPurseRepository;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.WithdrawRepository;
import com.newzkl.platform.base.biz.finance.model.assembler.AccountPurseAlterRecordAssembler;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseQuery;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 账户查询已使用金额回填测试
 *
 * <p>CCI 科目回填已使用金额, 口径为累计入账总额减当前余额 (统计方向为支出):
 * 转赠转出/组合支付扣款计入, 返还入账自动冲抵; 其余科目不外露本字段。</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("账户查询已使用金额")
class AccountPurseDomainImplCciUsedAmountTest {

    @Mock
    private AccountPurseRepository accountPurseRepository;

    @Mock
    private AccountPurseAlterRecordAssembler accountPurseAlterRecordAssembler;

    @Mock
    private CciCommissionApi cciCommissionApi;

    @Mock
    private WithdrawRepository withdrawRepository;

    @InjectMocks
    private AccountPurseDomainImpl accountPurseDomain;

    @Test
    @DisplayName("CCI 账户: 已使用 = 累计入账 - 当前余额")
    void queryAccountPurse_shouldFillUsedAmountForCci() {
        AccountPurseVO cci = new AccountPurseVO();
        cci.setPurseType(PurseEnum.Type.CCI);
        cci.setTotalAmount(Money.of("100.00"));
        cci.setAmount(Money.of("44.12"));
        when(accountPurseRepository.queryAccountPurse(any(AccountPurseQuery.class)))
                .thenReturn(List.of(cci));

        List<AccountPurseVO> result = accountPurseDomain.queryAccountPurse(new AccountPurseQuery());

        assertEquals(1, result.size());
        assertEquals(0, Money.of("55.88").getAmount().compareTo(result.get(0).getUsedAmount().getAmount()));
    }

    @Test
    @DisplayName("CCI 账户金额为空: 已使用按 0 返回")
    void queryAccountPurse_shouldFillZeroWhenCciAmountMissing() {
        AccountPurseVO cci = new AccountPurseVO();
        cci.setPurseType(PurseEnum.Type.CCI);
        when(accountPurseRepository.queryAccountPurse(any(AccountPurseQuery.class)))
                .thenReturn(List.of(cci));

        List<AccountPurseVO> result = accountPurseDomain.queryAccountPurse(new AccountPurseQuery());

        assertEquals(1, result.size());
        assertEquals(0, Money.ZERO.getAmount().compareTo(result.get(0).getUsedAmount().getAmount()));
    }

    @Test
    @DisplayName("非 CCI 科目: 已使用不外露")
    void queryAccountPurse_shouldNotFillUsedAmountForOtherPurse() {
        AccountPurseVO balance = new AccountPurseVO();
        balance.setPurseType(PurseEnum.Type.BALANCE);
        balance.setTotalAmount(Money.of("100.00"));
        balance.setAmount(Money.of("44.12"));
        when(accountPurseRepository.queryAccountPurse(any(AccountPurseQuery.class)))
                .thenReturn(List.of(balance));

        List<AccountPurseVO> result = accountPurseDomain.queryAccountPurse(new AccountPurseQuery());

        assertEquals(1, result.size());
        assertNull(result.get(0).getUsedAmount());
    }
}
