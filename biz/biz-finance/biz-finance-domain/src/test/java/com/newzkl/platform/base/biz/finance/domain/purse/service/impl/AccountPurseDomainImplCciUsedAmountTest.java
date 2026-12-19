package com.newzkl.platform.base.biz.finance.domain.purse.service.impl;

import com.newzkl.platform.base.biz.finance.domain.adapt.repository.AccountPurseRepository;
import com.newzkl.platform.base.biz.finance.model.assembler.AccountPurseAlterRecordAssembler;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseQuery;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 单账户查询已使用金额回填测试
 *
 * <p>CCI币科目回填已使用金额, 口径为累计入账总额减当前余额; 其余科目不外露本字段</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("单账户查询已使用金额")
class AccountPurseDomainImplCciUsedAmountTest {

    @Mock
    private AccountPurseRepository accountPurseRepository;
    @Mock
    private AccountPurseAlterRecordAssembler accountPurseAlterRecordAssembler;

    @Test
    @DisplayName("CCI币账户: 已使用 = 累计入账 - 当前余额")
    void queryAccountPurse_shouldFillUsedAmountForCciCoin() {
        AccountPurseVO cciCoin = new AccountPurseVO();
        cciCoin.setPurseType(PurseEnum.Type.CCI_COIN);
        cciCoin.setTotalAmount(Money.of("100.00"));
        cciCoin.setAmount(Money.of("44.12"));
        when(accountPurseRepository.queryAccountPurse(any(AccountPurseQuery.class)))
                .thenReturn(List.of(cciCoin));

        List<AccountPurseVO> result = domain().queryAccountPurse(query());

        assertEquals(1, result.size());
        assertEquals(Money.of("55.88").getCent(), result.get(0).getUsedAmount().getCent());
    }

    @Test
    @DisplayName("CCI币账户金额为空: 已使用按 0 返回")
    void queryAccountPurse_shouldFillZeroWhenCciCoinAmountMissing() {
        AccountPurseVO cciCoin = new AccountPurseVO();
        cciCoin.setPurseType(PurseEnum.Type.CCI_COIN);
        when(accountPurseRepository.queryAccountPurse(any(AccountPurseQuery.class)))
                .thenReturn(List.of(cciCoin));

        List<AccountPurseVO> result = domain().queryAccountPurse(query());

        assertEquals(1, result.size());
        assertEquals(Money.ZERO.getCent(), result.get(0).getUsedAmount().getCent());
    }

    @Test
    @DisplayName("非 CCI币科目: 已使用不外露")
    void queryAccountPurse_shouldNotFillUsedAmountForOtherPurse() {
        AccountPurseVO balance = new AccountPurseVO();
        balance.setPurseType(PurseEnum.Type.BALANCE);
        balance.setTotalAmount(Money.of("100.00"));
        balance.setAmount(Money.of("44.12"));
        AccountPurseVO legacyCci = new AccountPurseVO();
        legacyCci.setPurseType(PurseEnum.Type.CCI);
        legacyCci.setTotalAmount(Money.of("100.00"));
        legacyCci.setAmount(Money.of("44.12"));
        when(accountPurseRepository.queryAccountPurse(any(AccountPurseQuery.class)))
                .thenReturn(List.of(balance, legacyCci));

        List<AccountPurseVO> result = domain().queryAccountPurse(query());

        assertEquals(2, result.size());
        assertNull(result.get(0).getUsedAmount());
        assertNull(result.get(1).getUsedAmount());
    }

    private static AccountPurseQuery query() {
        AccountPurseQuery query = new AccountPurseQuery();
        query.setAccountType(PurseEnum.User.MEMBER);
        return query;
    }

    private AccountPurseDomainImpl domain() {
        return new AccountPurseDomainImpl(accountPurseRepository, accountPurseAlterRecordAssembler, null, null);
    }
}
