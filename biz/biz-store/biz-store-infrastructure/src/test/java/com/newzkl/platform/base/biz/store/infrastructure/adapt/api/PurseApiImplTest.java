package com.newzkl.platform.base.biz.store.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.finance.facade.PurseFacade;
import com.newzkl.platform.base.biz.finance.facade.model.AccountTripartitePurseRpcQuery;
import com.newzkl.platform.base.biz.finance.facade.model.AccountTripartitePurseRpcVO;
import com.newzkl.platform.base.biz.finance.facade.model.PurseBalanceRpcVO;
import com.newzkl.platform.base.biz.store.model.dto.StoreBankAccountDTO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.AccountPurseRpcQuery;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 门店钱包出站端口测试
 */
@DisplayName("门店钱包出站端口")
class PurseApiImplTest {

    @Test
    @DisplayName("按渠道采购金科目查询并汇总余额")
    void queryChannelPurchaseBalance_sumsChannelPurchaseAmount() {
        PurseFacade facade = mock(PurseFacade.class);
        PurseApiImpl api = api(facade);
        PurseBalanceRpcVO first = purse(100L, Money.of("300"));
        PurseBalanceRpcVO second = purse(100L, Money.of("50"));
        when(facade.queryAccountPurse(any(AccountPurseRpcQuery.class))).thenReturn(List.of(first, second));

        Money result = api.queryChannelPurchaseBalance(100L);

        assertEquals(Money.of("350"), result);
        ArgumentCaptor<AccountPurseRpcQuery> captor = ArgumentCaptor.forClass(AccountPurseRpcQuery.class);
        verify(facade).queryAccountPurse(captor.capture());
        AccountPurseRpcQuery query = captor.getValue();
        assertEquals(List.of(100L), query.getAccountIdList());
        assertEquals(AccountEnum.Identity.CHANNEL, query.getIdentity());
        assertEquals(List.of(PurseEnum.Type.CHANNEL_PURCHASE), query.getPurseTypeList());
    }

    @Test
    @DisplayName("无钱包记录时返回零元")
    void queryChannelPurchaseBalance_returnsZeroWhenNoRecord() {
        PurseFacade facade = mock(PurseFacade.class);
        PurseApiImpl api = api(facade);
        when(facade.queryAccountPurse(any(AccountPurseRpcQuery.class))).thenReturn(List.of());

        Money result = api.queryChannelPurchaseBalance(100L);

        assertEquals(Money.ZERO, result);
    }

    @Test
    @DisplayName("账号ID为空时返回零元且不调用远程")
    void queryChannelPurchaseBalance_returnsZeroWhenAccountIdNull() {
        PurseFacade facade = mock(PurseFacade.class);
        PurseApiImpl api = api(facade);

        Money result = api.queryChannelPurchaseBalance(null);

        assertTrue(Money.isNull(result) || Money.ZERO.equals(result));
        verify(facade, never()).queryAccountPurse(any(AccountPurseRpcQuery.class));
    }

    @Test
    @DisplayName("查询门店银行账户: 映射银行卡号、账户状态与开户主体")
    void queryStoreBankAccount_shouldMapFields() {
        PurseFacade facade = mock(PurseFacade.class);
        PurseApiImpl api = api(facade);
        AccountTripartitePurseRpcVO rpcVO = new AccountTripartitePurseRpcVO();
        rpcVO.setBankNo("622200001234");
        rpcVO.setUserStatus(PurseEnum.TripartitePurchaseStatus.NORMAL);
        rpcVO.setAccountName("测试主体");
        when(facade.queryAccountTripartitePurse(any(AccountTripartitePurseRpcQuery.class))).thenReturn(rpcVO);

        StoreBankAccountDTO result = api.queryStoreBankAccount(100L);

        assertEquals("622200001234", result.getBankNo());
        assertEquals(PurseEnum.TripartitePurchaseStatus.NORMAL, result.getUserStatus());
        assertEquals("测试主体", result.getAccountName());
        ArgumentCaptor<AccountTripartitePurseRpcQuery> captor =
                ArgumentCaptor.forClass(AccountTripartitePurseRpcQuery.class);
        verify(facade).queryAccountTripartitePurse(captor.capture());
        assertEquals(100L, captor.getValue().getAccountId());
    }

    @Test
    @DisplayName("查询门店银行账户: 账号ID为空返回 null 且不调用远程")
    void queryStoreBankAccount_shouldReturnNullWhenAccountIdNull() {
        PurseFacade facade = mock(PurseFacade.class);
        PurseApiImpl api = api(facade);

        StoreBankAccountDTO result = api.queryStoreBankAccount(null);

        assertNull(result);
        verify(facade, never()).queryAccountTripartitePurse(any(AccountTripartitePurseRpcQuery.class));
    }

    @Test
    @DisplayName("查询门店银行账户: 远程空对象返回字段为 null 的 DTO")
    void queryStoreBankAccount_shouldReturnEmptyFieldsWhenNoOpenAccount() {
        PurseFacade facade = mock(PurseFacade.class);
        PurseApiImpl api = api(facade);
        when(facade.queryAccountTripartitePurse(any(AccountTripartitePurseRpcQuery.class)))
                .thenReturn(new AccountTripartitePurseRpcVO());

        StoreBankAccountDTO result = api.queryStoreBankAccount(100L);

        assertNotNull(result);
        assertNull(result.getBankNo());
        assertNull(result.getUserStatus());
        assertNull(result.getAccountName());
    }

    private PurseBalanceRpcVO purse(Long accountId, Money amount) {
        PurseBalanceRpcVO vo = new PurseBalanceRpcVO();
        vo.setAccountId(accountId);
        vo.setPurseType(PurseEnum.Type.CHANNEL_PURCHASE);
        vo.setAmount(amount);
        return vo;
    }

    private PurseApiImpl api(PurseFacade facade) {
        PurseApiImpl api = new PurseApiImpl();
        ReflectionTestUtils.setField(api, "purseFacade", facade);
        return api;
    }
}
