package com.newzkl.platform.base.biz.finance.application.provider;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.application.purse.service.PurseService;
import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.TripartitePurseDomain;
import com.newzkl.platform.base.biz.finance.facade.model.InitFinanceReq;
import com.newzkl.platform.base.biz.finance.facade.model.PurseAlterRpcReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.AddAccountPurseReq;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseAlterRecordVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * CCI币账户钱包承载测试
 *
 * <p>覆盖 CCI币账户科目与应用市场奖励动账类型、会员开户初始化、存量账号缺行补建入账
 * 与同单号重复入账幂等</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("CCI币账户钱包承载")
class PurseFacadeImplCciCoinTest {

    @Mock
    private AccountPurseDomain accountPurseDomain;

    @Mock
    private AccountPurseConfigDomain accountPurseConfigDomain;

    @Mock
    private PurseService purseService;

    @Mock
    private TripartitePurseDomain tripartitePurseDomain;

    @InjectMocks
    private PurseFacadeImpl purseFacade;

    private PurseAlterRpcReq cciCoinAlterReq() {
        PurseAlterRpcReq req = new PurseAlterRpcReq();
        req.setAccountId(9L);
        req.setIdentity(AccountEnum.Identity.MEMBER);
        req.setPurseType(PurseEnum.Type.CCI_COIN);
        req.setAmount(Money.of("12.34"));
        req.setAlterType(PurseEnum.AlterType.APPMARKET_REWARD);
        req.setBizNo("REC-1");
        return req;
    }

    private Page<AccountPurseAlterRecordVO> emptyAlterPage() {
        return new Page<>();
    }

    @Test
    @DisplayName("新增枚举: CCI币账户与应用市场奖励动账类型")
    void enums_shouldAddCciCoinAndAppMarketReward() {
        assertEquals(16, PurseEnum.Type.CCI_COIN.getCode());
        assertTrue(PurseEnum.Type.CCI_COIN.isCentUnit());
        assertFalse(PurseEnum.Type.CCI_COIN.isTotalRelation());
        assertEquals("CCI币账户", PurseEnum.Type.CCI_COIN.getValue());
        assertEquals(42, PurseEnum.AlterType.APPMARKET_REWARD.getCode());
        assertEquals("应用市场奖励", PurseEnum.AlterType.APPMARKET_REWARD.getValue());
    }

    @Test
    @DisplayName("会员开户: 包含余额/CCI/CCI币三个科目")
    void initFinance_member_shouldIncludeCciCoinPurse() {
        when(accountPurseDomain.queryAccountPurse(any(AccountPurseQuery.class))).thenReturn(List.of());
        InitFinanceReq req = new InitFinanceReq();
        req.setAccountId(9L);
        req.setPurseUser(PurseEnum.User.MEMBER);

        purseFacade.initFinance(req);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<AddAccountPurseReq>> captor = ArgumentCaptor.forClass(List.class);
        verify(accountPurseDomain).addAccountPurse(captor.capture());
        Set<PurseEnum.Type> types = captor.getValue().stream()
                .map(AddAccountPurseReq::getPurseType)
                .collect(Collectors.toSet());
        assertTrue(types.contains(PurseEnum.Type.BALANCE));
        assertTrue(types.contains(PurseEnum.Type.CCI));
        assertTrue(types.contains(PurseEnum.Type.CCI_COIN));
    }

    @Test
    @DisplayName("存量账缺少 CCI币科目行: 补建科目后入账")
    void purseAdd_missingCciCoinPurse_shouldCreateThenAdd() {
        when(accountPurseDomain.queryAccountPurseAlterRecords(any(AccountPurseAlterRecordQuery.class)))
                .thenReturn(emptyAlterPage());
        when(accountPurseDomain.queryAccountPurse(any(AccountPurseQuery.class))).thenReturn(List.of());

        purseFacade.purseAdd(cciCoinAlterReq());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<AddAccountPurseReq>> addPurseCaptor = ArgumentCaptor.forClass(List.class);
        verify(accountPurseDomain).addAccountPurse(addPurseCaptor.capture());
        assertEquals(PurseEnum.Type.CCI_COIN, addPurseCaptor.getValue().get(0).getPurseType());
        ArgumentCaptor<AccountPurseAlterRecordReq[]> alterCaptor =
                ArgumentCaptor.forClass(AccountPurseAlterRecordReq[].class);
        verify(accountPurseDomain).addAmount(alterCaptor.capture());
        assertEquals(PurseEnum.Type.CCI_COIN, alterCaptor.getValue()[0].getPurseType());
        assertEquals(PurseEnum.AlterType.APPMARKET_REWARD, alterCaptor.getValue()[0].getAlterType());
    }

    @Test
    @DisplayName("已有 CCI币科目行: 不重复补建, 直接入账")
    void purseAdd_existingCciCoinPurse_shouldNotCreate() {
        when(accountPurseDomain.queryAccountPurseAlterRecords(any(AccountPurseAlterRecordQuery.class)))
                .thenReturn(emptyAlterPage());
        when(accountPurseDomain.queryAccountPurse(any(AccountPurseQuery.class)))
                .thenReturn(List.of(new AccountPurseVO()));

        purseFacade.purseAdd(cciCoinAlterReq());

        verify(accountPurseDomain, never()).addAccountPurse(any());
        ArgumentCaptor<AccountPurseAlterRecordReq[]> alterCaptor =
                ArgumentCaptor.forClass(AccountPurseAlterRecordReq[].class);
        verify(accountPurseDomain).addAmount(alterCaptor.capture());
    }

    @Test
    @DisplayName("同业务单号重复入账: 跳过且不报错")
    void purseAdd_duplicateBizNo_shouldSkip() {
        Page<AccountPurseAlterRecordVO> page = new Page<>();
        page.setRecords(List.of(new AccountPurseAlterRecordVO()));
        when(accountPurseDomain.queryAccountPurseAlterRecords(any(AccountPurseAlterRecordQuery.class)))
                .thenReturn(page);

        purseFacade.purseAdd(cciCoinAlterReq());

        verify(accountPurseDomain, never()).addAmount(any(AccountPurseAlterRecordReq[].class));
        verify(accountPurseDomain, never()).addAccountPurse(any());
    }
}
