package com.newzkl.platform.base.biz.finance.domain.purse.service.impl;

import com.newzkl.platform.base.biz.finance.domain.adapt.repository.AccountPurseRepository;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountTripartitePurseQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.BankCardBindReq;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountTripartitePurseVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.BankCardVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 会员银行卡默认标记测试 (slug34: 单默认语义, 设新卡先清旧标记)
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("会员银行卡默认标记")
class TripartitePurseDomainImplTest {

    private static final Long ACCOUNT_ID = 1001L;
    private static final String CARD_NO = "622200001234";

    @Mock
    private AccountPurseRepository accountPurseRepository;

    private TripartitePurseDomainImpl domain;

    @BeforeEach
    void setUp() {
        domain = new TripartitePurseDomainImpl(accountPurseRepository);
    }

    @Test
    @DisplayName("设置默认卡: 先清旧标记再标新卡, 顺序不可颠倒")
    void setDefaultShouldClearBeforeMark() {
        when(accountPurseRepository.markBankCardDefault(ACCOUNT_ID, CARD_NO)).thenReturn(1);

        domain.setDefaultBankCard(CARD_NO, ACCOUNT_ID);

        InOrder inOrder = inOrder(accountPurseRepository);
        inOrder.verify(accountPurseRepository).clearBankCardDefault(ACCOUNT_ID);
        inOrder.verify(accountPurseRepository).markBankCardDefault(ACCOUNT_ID, CARD_NO);
    }

    @Test
    @DisplayName("设置默认卡: 卡不存在或已解绑(命中 0 行)抛业务异常")
    void setDefaultMarkZeroRowShouldThrow() {
        when(accountPurseRepository.markBankCardDefault(ACCOUNT_ID, CARD_NO)).thenReturn(0);

        assertThrows(BusinessException.class, () -> domain.setDefaultBankCard(CARD_NO, ACCOUNT_ID));
        verify(accountPurseRepository).clearBankCardDefault(ACCOUNT_ID);
    }

    @Test
    @DisplayName("绑定第一张卡自动设为默认卡")
    void bindFirstCardShouldBeDefault() {
        when(accountPurseRepository.queryAccountTripartitePurseList(any())).thenReturn(new java.util.ArrayList<>());

        domain.bindBankCard(bindReq(), ACCOUNT_ID);

        ArgumentCaptor<AccountTripartitePurseVO> captor = ArgumentCaptor.forClass(AccountTripartitePurseVO.class);
        verify(accountPurseRepository).addAccountTripartitePurse(captor.capture());
        assertEquals(CommonEnum.YesOrNo.YES, captor.getValue().getIsDefault());
        assertEquals(PurseEnum.TripartitePurseDataType.BANK_CARD, captor.getValue().getDataType());
    }

    @Test
    @DisplayName("已持有卡再绑卡不自动设默认")
    void bindNonFirstCardShouldNotBeDefault() {
        AccountTripartitePurseVO existing = new AccountTripartitePurseVO();
        existing.setAccountId(ACCOUNT_ID);
        existing.setDataType(PurseEnum.TripartitePurseDataType.BANK_CARD);
        when(accountPurseRepository.queryAccountTripartitePurseList(any())).thenReturn(List.of(existing));

        domain.bindBankCard(bindReq(), ACCOUNT_ID);

        ArgumentCaptor<AccountTripartitePurseVO> captor = ArgumentCaptor.forClass(AccountTripartitePurseVO.class);
        verify(accountPurseRepository).addAccountTripartitePurse(captor.capture());
        assertEquals(CommonEnum.YesOrNo.NO, captor.getValue().getIsDefault());
    }

    @Test
    @DisplayName("银行卡列表透出默认标记: YES 转 true, NO 转 false")
    void queryBankCardListShouldMapDefaultFlag() {
        AccountTripartitePurseVO defaultCard = purseCard(CommonEnum.YesOrNo.YES);
        AccountTripartitePurseVO normalCard = purseCard(CommonEnum.YesOrNo.NO);
        when(accountPurseRepository.queryAccountTripartitePurseList(any())).thenReturn(List.of(defaultCard, normalCard));

        List<BankCardVO> cards = domain.queryBankCardList(ACCOUNT_ID);

        assertEquals(2, cards.size());
        assertTrue(cards.get(0).getIsDefault());
        assertFalse(cards.get(1).getIsDefault());
    }

    @Test
    @DisplayName("查询汇付开户记录: 仅按汇付开户类型查询并返回首条")
    void queryOpenAccountShouldFilterHuiFuAndReturnFirst() {
        AccountTripartitePurseVO openAccount = new AccountTripartitePurseVO();
        openAccount.setAccountId(ACCOUNT_ID);
        openAccount.setDataType(PurseEnum.TripartitePurseDataType.HUI_FU);
        openAccount.setBankNo(CARD_NO);
        openAccount.setUserStatus(PurseEnum.TripartitePurchaseStatus.NORMAL);
        openAccount.setAccountName("测试主体");
        AccountTripartitePurseVO second = new AccountTripartitePurseVO();
        second.setAccountId(ACCOUNT_ID);
        second.setBankNo("622200009999");
        when(accountPurseRepository.queryAccountTripartitePurseList(any()))
                .thenReturn(List.of(openAccount, second));

        AccountTripartitePurseVO result = domain.queryOpenAccount(ACCOUNT_ID);

        assertEquals(openAccount, result);
        assertEquals(CARD_NO, result.getBankNo());
        assertEquals(PurseEnum.TripartitePurchaseStatus.NORMAL, result.getUserStatus());
        assertEquals("测试主体", result.getAccountName());
        ArgumentCaptor<AccountTripartitePurseQuery> captor = ArgumentCaptor.forClass(AccountTripartitePurseQuery.class);
        verify(accountPurseRepository).queryAccountTripartitePurseList(captor.capture());
        assertEquals(ACCOUNT_ID, captor.getValue().getAccountId());
        assertEquals(PurseEnum.TripartitePurseDataType.HUI_FU, captor.getValue().getDataType());
    }

    @Test
    @DisplayName("查询汇付开户记录: 无记录返回 null")
    void queryOpenAccountShouldReturnNullWhenAbsent() {
        when(accountPurseRepository.queryAccountTripartitePurseList(any())).thenReturn(List.of());

        assertNull(domain.queryOpenAccount(ACCOUNT_ID));
    }

    private static AccountTripartitePurseVO purseCard(CommonEnum.YesOrNo isDefault) {
        AccountTripartitePurseVO vo = new AccountTripartitePurseVO();
        vo.setAccountId(ACCOUNT_ID);
        vo.setDataType(PurseEnum.TripartitePurseDataType.BANK_CARD);
        vo.setBankName("测试银行");
        vo.setIsDefault(isDefault);
        return vo;
    }

    private static BankCardBindReq bindReq() {
        BankCardBindReq req = new BankCardBindReq();
        req.setCardNo(CARD_NO);
        req.setBankName("测试银行");
        req.setCardMobile("13800000000");
        return req;
    }
}
