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
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 账户查询席位个数出参测试
 *
 * <p>商品位账户复用 {@code amount}(Money) 装个数, <b>1 分 = 1 个</b>: 出参必须额外下发
 * 整型 {@code seatNum} (= amount 分值), 前端不再根据 Money 自行换算; 非商品位账户不填。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("账户查询席位个数")
class AccountPurseDomainImplSeatNumTest {

    @Mock
    private AccountPurseRepository accountPurseRepository;

    @Mock
    private AccountPurseAlterRecordAssembler accountPurseAlterRecordAssembler;

    @InjectMocks
    private AccountPurseDomainImpl accountPurseDomain;

    @Test
    @DisplayName("商品位账户: seatNum = amount 分值 (5 分 = 5 个)")
    void queryAccountPurse_shouldFillSeatNumForGoodsSeat() {
        AccountPurseVO seatPurse = new AccountPurseVO();
        seatPurse.setPurseType(PurseEnum.Type.GOODS_SEAT);
        seatPurse.setAmount(Money.of(5L));
        when(accountPurseRepository.queryAccountPurse(any(AccountPurseQuery.class)))
                .thenReturn(List.of(seatPurse));

        AccountPurseQuery query = new AccountPurseQuery();
        query.setAccountType(PurseEnum.User.SUPPLIER);
        List<AccountPurseVO> result = accountPurseDomain.queryAccountPurse(query);

        assertEquals(1, result.size());
        assertEquals(5, result.get(0).getSeatNum());
    }

    @Test
    @DisplayName("商品位账户金额为空语义: seatNum 回 0")
    void queryAccountPurse_shouldFillZeroWhenSeatAmountNull() {
        AccountPurseVO seatPurse = new AccountPurseVO();
        seatPurse.setPurseType(PurseEnum.Type.GOODS_SEAT);
        seatPurse.setAmount(Money.nullVal());
        when(accountPurseRepository.queryAccountPurse(any(AccountPurseQuery.class)))
                .thenReturn(List.of(seatPurse));

        AccountPurseQuery query = new AccountPurseQuery();
        query.setAccountType(PurseEnum.User.SUPPLIER);
        List<AccountPurseVO> result = accountPurseDomain.queryAccountPurse(query);

        assertEquals(0, result.get(0).getSeatNum());
    }

    @Test
    @DisplayName("非商品位账户: 不填 seatNum")
    void queryAccountPurse_shouldNotFillSeatNumForOtherPurse() {
        AccountPurseVO marketing = new AccountPurseVO();
        marketing.setPurseType(PurseEnum.Type.MARKETING);
        marketing.setAmount(Money.of("100"));
        when(accountPurseRepository.queryAccountPurse(any(AccountPurseQuery.class)))
                .thenReturn(List.of(marketing));

        AccountPurseQuery query = new AccountPurseQuery();
        query.setAccountType(PurseEnum.User.SUPPLIER);
        List<AccountPurseVO> result = accountPurseDomain.queryAccountPurse(query);

        assertNull(result.get(0).getSeatNum());
        assertEquals(0, result.get(0).getAmount().getAmount().compareTo(new java.math.BigDecimal("100")));
    }
}
