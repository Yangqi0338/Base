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
 * 算力余额整型出参测试
 *
 * <p>锁定口径: COMPUTING 行仅下发整型 {@code computingNum} (= 分槽位值), 同时清空
 * {@code amount}/{@code totalAmount}, 杜绝前端把算力值误读为人民币;
 * 其他科目 (营销金、商品位) 出参行为不受影响</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("算力余额整型出参")
class AccountPurseDomainImplComputingNumTest {

    @Mock
    private AccountPurseRepository accountPurseRepository;
    @Mock
    private AccountPurseAlterRecordAssembler accountPurseAlterRecordAssembler;

    @Test
    @DisplayName("查询: COMPUTING 行下发整型算力并清空金额字段")
    void queryShouldExposeComputingNumAndClearAmount() {
        List<AccountPurseVO> rows = List.of(purse(PurseEnum.Type.COMPUTING, 1000L));
        when(accountPurseRepository.queryAccountPurse(any(AccountPurseQuery.class))).thenReturn(rows);
        AccountPurseDomainImpl domain = new AccountPurseDomainImpl(accountPurseRepository, accountPurseAlterRecordAssembler, null, null, null);

        AccountPurseQuery query = new AccountPurseQuery();
        query.setAccountType(PurseEnum.User.SUPPLIER);
        List<AccountPurseVO> result = domain.queryAccountPurse(query);

        assertEquals(1000L, result.getFirst().getComputingNum());
        assertNull(result.getFirst().getAmount());
        assertNull(result.getFirst().getTotalAmount());
    }

    @Test
    @DisplayName("查询: 其他科目不受影响, computingNum 为 null")
    void queryShouldKeepOtherPurseTypesUntouched() {
        List<AccountPurseVO> rows = List.of(
                purse(PurseEnum.Type.MARKETING, 500L),
                purse(PurseEnum.Type.GOODS_SEAT, 5L));
        when(accountPurseRepository.queryAccountPurse(any(AccountPurseQuery.class))).thenReturn(rows);
        AccountPurseDomainImpl domain = new AccountPurseDomainImpl(accountPurseRepository, accountPurseAlterRecordAssembler, null, null, null);

        AccountPurseQuery query = new AccountPurseQuery();
        query.setAccountType(PurseEnum.User.SUPPLIER);
        List<AccountPurseVO> result = domain.queryAccountPurse(query);

        AccountPurseVO marketing = result.get(0);
        assertNull(marketing.getComputingNum());
        assertEquals(500L, marketing.getAmount().getCent());
        AccountPurseVO seat = result.get(1);
        assertNull(seat.getComputingNum());
        assertEquals(5, seat.getSeatNum());
    }

    /**
     * 构造钱包行视图
     *
     * @param purseType 科目类型
     * @param cent      amount 分值 (COMPUTING 行为算力整值)
     * @return 钱包行视图
     */
    private static AccountPurseVO purse(PurseEnum.Type purseType, Long cent) {
        AccountPurseVO vo = new AccountPurseVO();
        vo.setAccountId(1001L);
        vo.setPurseType(purseType);
        vo.setAccountType(PurseEnum.User.SUPPLIER);
        vo.setAmount(Money.of(cent));
        vo.setTotalAmount(Money.of(cent));
        return vo;
    }
}
