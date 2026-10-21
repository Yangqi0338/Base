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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 商品位流水出参口径测试
 *
 * <p>商品位在库中按 <b>1 席 = 1 分</b> 存储; 动账记录出参按 "<b>100 分 = 1 席</b>" 展示
 * (1.00 = 1 个): amount 放大 100 倍、seatNum 保留原始个数; 资金科目流水不变。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("商品位流水出参")
class AccountPurseDomainImplSeatRecordDisplayTest {

    @Mock
    private AccountPurseRepository accountPurseRepository;

    @Mock
    private AccountPurseAlterRecordAssembler accountPurseAlterRecordAssembler;

    @InjectMocks
    private AccountPurseDomainImpl accountPurseDomain;

    @Test
    @DisplayName("席位流水: 3 席存 3 分 → 出参 300 分 (3.00) 且 seatNum=3")
    void queryAlterRecords_shouldScaleSeatAmount() {
        AccountPurseAlterRecordVO record = seatRecord(Money.of(3L));
        when(accountPurseRepository.queryAccountPurseAlterRecords(any()))
                .thenReturn(pageOf(record));

        Page<AccountPurseAlterRecordVO> result =
                accountPurseDomain.queryAccountPurseAlterRecords(new AccountPurseAlterRecordQuery());

        AccountPurseAlterRecordVO out = result.getRecords().get(0);
        assertEquals(PurseEnum.Type.GOODS_SEAT, out.getPurseType());
        assertEquals(300L, out.getAmount().getCent());
        assertEquals(3, out.getSeatNum());
        // 其余字段保持
        assertEquals(PurseEnum.AlterType.SUPPLIER_GOODS_POSITION_SUB, out.getAlterType());
        assertEquals("SPU001", out.getJoinRecordKey());
    }

    @Test
    @DisplayName("资金科目流水: amount 不变, seatNum 保持 null")
    void queryAlterRecords_shouldNotTouchNonSeatRecord() {
        AccountPurseAlterRecordVO record = new AccountPurseAlterRecordVO();
        record.setPurseType(PurseEnum.Type.MARKETING);
        record.setAlterType(PurseEnum.AlterType.GOODS_POSITION_BUY);
        record.setAmount(Money.of("10"));
        when(accountPurseRepository.queryAccountPurseAlterRecords(any()))
                .thenReturn(pageOf(record));

        AccountPurseAlterRecordVO out = accountPurseDomain
                .queryAccountPurseAlterRecords(new AccountPurseAlterRecordQuery())
                .getRecords().get(0);

        assertEquals(1000L, out.getAmount().getCent());
        assertNull(out.getSeatNum());
    }

    @Test
    @DisplayName("席位流水金额为空语义: seatNum 记 0, amount 保持空")
    void queryAlterRecords_shouldHandleNullSeatAmount() {
        AccountPurseAlterRecordVO record = seatRecord(Money.nullVal());
        when(accountPurseRepository.queryAccountPurseAlterRecords(any()))
                .thenReturn(pageOf(record));

        AccountPurseAlterRecordVO out = accountPurseDomain
                .queryAccountPurseAlterRecords(new AccountPurseAlterRecordQuery())
                .getRecords().get(0);

        assertEquals(0, out.getSeatNum());
        assertTrue(Money.isNull(out.getAmount()));
    }

    @Test
    @DisplayName("渠道商转出记录: 席位流水同样按 ×100 展示")
    void queryChannelRollOutRecords_shouldScaleSeatAmount() {
        AccountPurseAlterRecordVO record = seatRecord(Money.of(5L));
        when(accountPurseRepository.queryChannelRollOutRecords(any()))
                .thenReturn(pageOf(record));

        AccountPurseAlterRecordVO out = accountPurseDomain
                .queryChannelRollOutRecords(new AccountPurseAlterRecordQuery())
                .getRecords().get(0);

        assertEquals(500L, out.getAmount().getCent());
        assertEquals(5, out.getSeatNum());
    }

    private AccountPurseAlterRecordVO seatRecord(Money amount) {
        AccountPurseAlterRecordVO record = new AccountPurseAlterRecordVO();
        record.setPurseType(PurseEnum.Type.GOODS_SEAT);
        record.setAlterType(PurseEnum.AlterType.SUPPLIER_GOODS_POSITION_SUB);
        record.setJoinRecordKey("SPU001");
        record.setAmount(amount);
        return record;
    }

    private Page<AccountPurseAlterRecordVO> pageOf(AccountPurseAlterRecordVO record) {
        Page<AccountPurseAlterRecordVO> page = new Page<>();
        page.setRecords(List.of(record));
        return page;
    }
}
