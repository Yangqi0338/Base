package com.newzkl.platform.base.biz.finance.domain.purse.service.impl;

import com.newzkl.platform.base.biz.finance.domain.adapt.repository.AccountPurseRepository;
import com.newzkl.platform.base.biz.finance.model.assembler.AccountPurseAlterRecordAssembler;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseAlterRecordVO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 冻结动账守卫命中行数测试 (slug23 plans/02: 余额/冻结额不足时不得判成功)
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("冻结动账按期望行数校验")
class AccountPurseDomainImplFrozenGuardTest {

    @Mock
    private AccountPurseRepository accountPurseRepository;
    @Mock
    private AccountPurseAlterRecordAssembler accountPurseAlterRecordAssembler;

    @Test
    @DisplayName("冻结命中一行即成功并落流水")
    void freezeHitOneRowShouldPass() {
        when(accountPurseRepository.freezeAccountPurseAmount(any(), any(), any())).thenReturn(1);
        stubAssembler();
        AccountPurseDomainImpl domain = new AccountPurseDomainImpl(accountPurseRepository, accountPurseAlterRecordAssembler, null, null, null);

        assertDoesNotThrow(() -> domain.freezeAmount(req(PurseEnum.Type.CCI, PurseEnum.AlterType.CCI_ORDER_PAY_FROZEN)));
        verify(accountPurseRepository).saveAccountPurseAlterRecord(anyList());
    }

    @Test
    @DisplayName("冻结命中 0 行视为余额不足抛错, 不落流水")
    void freezeHitZeroRowShouldFail() {
        when(accountPurseRepository.freezeAccountPurseAmount(any(), any(), any())).thenReturn(0);
        AccountPurseDomainImpl domain = new AccountPurseDomainImpl(accountPurseRepository, accountPurseAlterRecordAssembler, null, null, null);

        assertThrows(BusinessException.class, () -> domain.freezeAmount(req(PurseEnum.Type.CCI, PurseEnum.AlterType.CCI_ORDER_PAY_FROZEN)));
        verify(accountPurseRepository, never()).saveAccountPurseAlterRecord(anyList());
    }

    @Test
    @DisplayName("扣冻结: 非总账户科目命中一行即成功")
    void subFrozenNonTotalRelationHitOneRowShouldPass() {
        when(accountPurseRepository.subFrozenAccountPurseAmount(any(), any(), any())).thenReturn(1);
        stubAssembler();
        AccountPurseDomainImpl domain = new AccountPurseDomainImpl(accountPurseRepository, accountPurseAlterRecordAssembler, null, null, null);

        assertDoesNotThrow(() -> domain.subFrozenAmount(req(PurseEnum.Type.CCI, PurseEnum.AlterType.ORDER_PAY)));
    }

    @Test
    @DisplayName("扣冻结: 计入总账户科目只命中科目一行视为冻结额不足抛错")
    void subFrozenTotalRelationHitOnlyOneRowShouldFail() {
        when(accountPurseRepository.subFrozenAccountPurseAmount(any(), any(), any())).thenReturn(1);
        AccountPurseDomainImpl domain = new AccountPurseDomainImpl(accountPurseRepository, accountPurseAlterRecordAssembler, null, null, null);

        assertThrows(BusinessException.class, () -> domain.subFrozenAmount(req(PurseEnum.Type.BALANCE, PurseEnum.AlterType.ORDER_PAY)));
        verify(accountPurseRepository, never()).saveAccountPurseAlterRecord(anyList());
    }

    @Test
    @DisplayName("扣冻结: 计入总账户科目命中科目+TOTAL 两行即成功")
    void subFrozenTotalRelationHitTwoRowsShouldPass() {
        when(accountPurseRepository.subFrozenAccountPurseAmount(any(), any(), any())).thenReturn(2);
        stubAssembler();
        AccountPurseDomainImpl domain = new AccountPurseDomainImpl(accountPurseRepository, accountPurseAlterRecordAssembler, null, null, null);

        assertDoesNotThrow(() -> domain.subFrozenAmount(req(PurseEnum.Type.BALANCE, PurseEnum.AlterType.ORDER_PAY)));
        verify(accountPurseRepository).saveAccountPurseAlterRecord(anyList());
    }

    @Test
    @DisplayName("解冻命中一行即成功并落流水")
    void unfreezeHitOneRowShouldPass() {
        when(accountPurseRepository.unfreezeAccountPurseAmount(any(), any(), any())).thenReturn(1);
        stubAssembler();
        AccountPurseDomainImpl domain = new AccountPurseDomainImpl(accountPurseRepository, accountPurseAlterRecordAssembler, null, null, null);

        assertDoesNotThrow(() -> domain.unfreezeAmount(req(PurseEnum.Type.BALANCE, PurseEnum.AlterType.BALANCE_PAY_UNFREEZE)));
        verify(accountPurseRepository).saveAccountPurseAlterRecord(anyList());
    }

    @Test
    @DisplayName("解冻命中 0 行视为冻结额不足抛错, 不落流水")
    void unfreezeHitZeroRowShouldFail() {
        when(accountPurseRepository.unfreezeAccountPurseAmount(any(), any(), any())).thenReturn(0);
        AccountPurseDomainImpl domain = new AccountPurseDomainImpl(accountPurseRepository, accountPurseAlterRecordAssembler, null, null, null);

        assertThrows(BusinessException.class, () -> domain.unfreezeAmount(req(PurseEnum.Type.BALANCE, PurseEnum.AlterType.BALANCE_PAY_UNFREEZE)));
        verify(accountPurseRepository, never()).saveAccountPurseAlterRecord(anyList());
    }

    @Test
    @DisplayName("作用域三要素缺失拒绝执行: 冻结退化为无 WHERE 的全表 UPDATE")
    void missingScopeShouldThrowIllegalArgument() {
        AccountPurseDomainImpl domain = new AccountPurseDomainImpl(accountPurseRepository, accountPurseAlterRecordAssembler, null, null, null);
        AccountPurseAlterRecordReq req = req(PurseEnum.Type.CCI, PurseEnum.AlterType.CCI_ORDER_PAY_FROZEN);
        req.setAccountType(null);

        assertThrows(IllegalArgumentException.class, () -> domain.freezeAmount(req));
    }

    private void stubAssembler() {
        AccountPurseAlterRecordVO vo = new AccountPurseAlterRecordVO();
        vo.setRemark("test");
        lenient().when(accountPurseAlterRecordAssembler.req2VO(any(AccountPurseAlterRecordReq.class))).thenReturn(vo);
    }

    private static AccountPurseAlterRecordReq req(PurseEnum.Type purseType, PurseEnum.AlterType alterType) {
        AccountPurseAlterRecordReq req = new AccountPurseAlterRecordReq();
        req.setAccountId(1001L);
        req.setAccountType(PurseEnum.User.MEMBER);
        req.setPurseType(purseType);
        req.setAmount(Money.of(5_000L));
        req.setAlterType(alterType);
        req.setJoinRecordKey("ORDER-1");
        return req;
    }
}
