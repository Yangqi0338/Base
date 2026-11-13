package com.newzkl.platform.base.biz.finance.domain.purse.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.AccountPurseRepository;
import com.newzkl.platform.base.biz.finance.model.assembler.AccountPurseAlterRecordAssembler;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordQuery;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseAlterRecordVO;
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
 * 区块链流水出参口径测试
 *
 * <p>链账户流水在库中按 1 分槽位 = 1 次存储; 动账记录出参只下发整型 {@code timesNum},
 * 同时清空 {@code amount}, 避免上链次数被误读为人民币金额; 其他科目流水不变。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("区块链流水出参")
class AccountPurseDomainImplBlockChainRecordDisplayTest {

    @Mock
    private AccountPurseRepository accountPurseRepository;

    @Mock
    private AccountPurseAlterRecordAssembler accountPurseAlterRecordAssembler;

    @InjectMocks
    private AccountPurseDomainImpl accountPurseDomain;

    @Test
    @DisplayName("链账户流水: 5 次存 5 分 → timesNum=5, amount 置空")
    void queryAlterRecords_shouldExposeTimesNumAndClearAmount() {
        AccountPurseAlterRecordVO record = blockChainRecord(Money.of(5L));
        when(accountPurseRepository.queryAccountPurseAlterRecords(any())).thenReturn(pageOf(record));

        Page<AccountPurseAlterRecordVO> result =
                accountPurseDomain.queryAccountPurseAlterRecords(new AccountPurseAlterRecordQuery());

        AccountPurseAlterRecordVO out = result.getRecords().get(0);
        assertEquals(PurseEnum.Type.BLOCK_CHAIN, out.getPurseType());
        assertEquals(5, out.getTimesNum());
        assertNull(out.getAmount());
        assertEquals(PurseEnum.AlterType.BLOCKCHAIN_PACKAGE_BUY, out.getAlterType());
        assertEquals("T1", out.getJoinRecordKey());
    }

    @Test
    @DisplayName("链账户流水金额为空: timesNum 记 0")
    void queryAlterRecords_shouldTreatNullAmountAsZero() {
        AccountPurseAlterRecordVO record = blockChainRecord(Money.nullVal());
        when(accountPurseRepository.queryAccountPurseAlterRecords(any())).thenReturn(pageOf(record));

        AccountPurseAlterRecordVO out = accountPurseDomain
                .queryAccountPurseAlterRecords(new AccountPurseAlterRecordQuery()).getRecords().get(0);

        assertEquals(0, out.getTimesNum());
    }

    @Test
    @DisplayName("其他科目流水: timesNum 保持 null, amount 不变")
    void queryAlterRecords_shouldNotTouchOtherPurseRecords() {
        AccountPurseAlterRecordVO record = new AccountPurseAlterRecordVO();
        record.setPurseType(PurseEnum.Type.MARKETING);
        record.setAmount(Money.of(500L));
        when(accountPurseRepository.queryAccountPurseAlterRecords(any())).thenReturn(pageOf(record));

        AccountPurseAlterRecordVO out = accountPurseDomain
                .queryAccountPurseAlterRecords(new AccountPurseAlterRecordQuery()).getRecords().get(0);

        assertNull(out.getTimesNum());
        assertEquals(500L, out.getAmount().getCent());
    }

    /**
     * 构造区块链流水
     *
     * @param amount 库存槽位金额
     * @return 变动记录
     */
    private static AccountPurseAlterRecordVO blockChainRecord(Money amount) {
        AccountPurseAlterRecordVO record = new AccountPurseAlterRecordVO();
        record.setAccountId(90001L);
        record.setPurseType(PurseEnum.Type.BLOCK_CHAIN);
        record.setAlterType(PurseEnum.AlterType.BLOCKCHAIN_PACKAGE_BUY);
        record.setAmount(amount);
        record.setJoinRecordKey("T1");
        return record;
    }

    /**
     * 包装单条分页
     *
     * @param record 变动记录
     * @return 分页
     */
    private static Page<AccountPurseAlterRecordVO> pageOf(AccountPurseAlterRecordVO record) {
        Page<AccountPurseAlterRecordVO> page = new Page<>();
        page.setRecords(List.of(record));
        return page;
    }
}
