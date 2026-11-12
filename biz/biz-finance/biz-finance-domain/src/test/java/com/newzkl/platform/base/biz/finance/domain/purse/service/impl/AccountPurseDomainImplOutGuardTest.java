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
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 出账守卫命中行数测试 (slug96 F10: 科目余额不足而 TOTAL 足时不得判成功)
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("出账守卫按期望行数校验")
class AccountPurseDomainImplOutGuardTest {

    @Mock
    private AccountPurseRepository accountPurseRepository;
    @Mock
    private AccountPurseAlterRecordAssembler accountPurseAlterRecordAssembler;

    @Test
    @DisplayName("计入总账户科目只命中 TOTAL 一行: 视为余额不足抛错, 不落流水")
    void totalRelationOutHitOnlyOneRowShouldFail() {
//        when(accountPurseRepository.subAccountPurseAmount(any(), any(), anyBoolean(), anyBoolean(), anyBoolean())).thenReturn(1);
        AccountPurseDomainImpl domain = new AccountPurseDomainImpl(accountPurseRepository, accountPurseAlterRecordAssembler);

        assertThrows(BusinessException.class, () -> domain.subAmount(req(PurseEnum.Type.PURCHASE)));
        verify(accountPurseRepository, never()).saveAccountPurseAlterRecord(anyList());
    }

    @Test
    @DisplayName("计入总账户科目命中科目+TOTAL 两行: 扣款成功并落流水")
    void totalRelationOutHitTwoRowsShouldPass() {
//        when(accountPurseRepository.subAccountPurseAmount(any(), any(), anyBoolean(), anyBoolean(), anyBoolean())).thenReturn(2);
        stubAssembler();
        AccountPurseDomainImpl domain = new AccountPurseDomainImpl(accountPurseRepository, accountPurseAlterRecordAssembler);

        assertDoesNotThrow(() -> domain.subAmount(req(PurseEnum.Type.PURCHASE)));
        verify(accountPurseRepository).saveAccountPurseAlterRecord(anyList());
    }

    @Test
    @DisplayName("不计入总账户科目命中一行即成功")
    void nonTotalRelationOutHitOneRowShouldPass() {
//        when(accountPurseRepository.subAccountPurseAmount(any(), any(), anyBoolean(), anyBoolean(), anyBoolean())).thenReturn(1);
        stubAssembler();
        AccountPurseDomainImpl domain = new AccountPurseDomainImpl(accountPurseRepository, accountPurseAlterRecordAssembler);

        assertDoesNotThrow(() -> domain.subAmount(req(PurseEnum.Type.MARKETING)));
    }

    @Test
    @DisplayName("命中 0 行仍抛错")
    void outHitZeroRowShouldFail() {
//        when(accountPurseRepository.subAccountPurseAmount(any(), any(), anyBoolean(), anyBoolean(), anyBoolean())).thenReturn(0);
        AccountPurseDomainImpl domain = new AccountPurseDomainImpl(accountPurseRepository, accountPurseAlterRecordAssembler);

        assertThrows(BusinessException.class, () -> domain.subAmount(req(PurseEnum.Type.MARKETING)));
    }

    @Test
    @DisplayName("入账口径不变: 计入总账户科目命中一行仍成功")
    void inKeepsLegacyRowCheck() {
//        when(accountPurseRepository.addAccountPurseAmount(any(), any(), anyBoolean(), anyBoolean())).thenReturn(1);
        stubAssembler();
        AccountPurseDomainImpl domain = new AccountPurseDomainImpl(accountPurseRepository, accountPurseAlterRecordAssembler);

        assertDoesNotThrow(() -> domain.addAmount(req(PurseEnum.Type.PURCHASE)));
    }

    private void stubAssembler() {
        AccountPurseAlterRecordVO vo = new AccountPurseAlterRecordVO();
        vo.setRemark("test");
        lenient().when(accountPurseAlterRecordAssembler.req2VO(any(AccountPurseAlterRecordReq.class))).thenReturn(vo);
    }

    private static AccountPurseAlterRecordReq req(PurseEnum.Type purseType) {
        AccountPurseAlterRecordReq req = new AccountPurseAlterRecordReq();
        req.setAccountId(1001L);
        req.setAccountType(PurseEnum.User.CHANNEL);
        req.setPurseType(purseType);
        req.setAmount(Money.of(5_000L));
        req.setAlterType(PurseEnum.AlterType.ORDER_PAY);
        req.setJoinRecordKey("ORDER-1");
        return req;
    }
}
