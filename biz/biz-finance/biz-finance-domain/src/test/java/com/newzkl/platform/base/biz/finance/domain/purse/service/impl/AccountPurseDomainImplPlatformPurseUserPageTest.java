package com.newzkl.platform.base.biz.finance.domain.purse.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.CciCommissionApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.AccountPurseRepository;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.WithdrawRepository;
import com.newzkl.platform.base.biz.finance.model.assembler.AccountPurseAlterRecordAssembler;
import com.newzkl.platform.base.biz.finance.model.purse.req.PlatformPurseUserQuery;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.PlatformPurseUserVO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.AccountGroupVO;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;

/**
 * 平台钱包用户列表测试
 *
 * <p>覆盖科目白名单拒绝、累计结算金额回填 (无已入账记录缺省 0)、昵称/头像批量回填与
 * 资料查询失败降级; Money 无自定义 equals, 金额断言用 getAmount().doubleValue()</p>
 */
@ExtendWith(MockitoExtension.class)
class AccountPurseDomainImplPlatformPurseUserPageTest {

    @Mock
    private AccountPurseRepository accountPurseRepository;
    @Mock
    private AccountPurseAlterRecordAssembler accountPurseAlterRecordAssembler;
    @Mock
    private CciCommissionApi cciCommissionApi;
    @Mock
    private AccountApi accountApi;
    @Mock
    private WithdrawRepository withdrawRepository;

    private AccountPurseDomainImpl domain;

    @BeforeEach
    void setUp() {
        domain = new AccountPurseDomainImpl(accountPurseRepository, accountPurseAlterRecordAssembler,
                cciCommissionApi, accountApi, withdrawRepository);
    }

    private Page<AccountPurseVO> accountPage(long total, Long... accountIds) {
        Page<AccountPurseVO> page = new Page<>(1, 10, total);
        List<AccountPurseVO> records = new java.util.ArrayList<>();
        for (Long accountId : accountIds) {
            AccountPurseVO vo = new AccountPurseVO();
            vo.setAccountId(accountId);
            vo.setPurseType(PurseEnum.Type.BALANCE);
            vo.setAmount(Money.of("6.00"));
            records.add(vo);
        }
        page.setRecords(records);
        return page;
    }

    private PlatformPurseUserQuery query(PurseEnum.Type purseType) {
        PlatformPurseUserQuery req = new PlatformPurseUserQuery();
        req.setPurseType(purseType);
        return req;
    }

    private AccountGroupVO account(long id, String nickname, String head) {
        AccountGroupVO vo = new AccountGroupVO();
        vo.setId(id);
        vo.setNickname(nickname);
        vo.setHead(head);
        return vo;
    }

    @Test
    @DisplayName("其他科目拒绝: 仅开放余额/CCI, 其余抛参数异常")
    void otherPurseTypesShouldBeRejected() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> domain.queryPlatformPurseUserPage(query(PurseEnum.Type.PURCHASE)));

        assertEquals("参数异常:平台钱包用户列表仅支持余额与CCI科目", exception.getMessage());
    }

    @Test
    @DisplayName("列表编排: 累计结算金额按账号回填, 无已入账记录缺省 0, 昵称/头像批量回填")
    void pageShouldFillSettledAmountAndUserInfo() {
        when(accountPurseRepository.queryPlatformPurseUserPage(any(PlatformPurseUserQuery.class)))
                .thenReturn(accountPage(2, 100L, 101L));
        Money settled = Money.of("10.00");
        when(cciCommissionApi.listEnteredCommission(eq(PurseEnum.Type.BALANCE), anyList()))
                .thenReturn(Map.of(100L, settled));
        when(accountApi.accounts(isNull(), anyList()))
                .thenReturn(List.of(account(100L, "张三", "http://head/100.png")));

        Page<PlatformPurseUserVO> result = domain.queryPlatformPurseUserPage(query(PurseEnum.Type.BALANCE));

        assertEquals(2, result.getRecords().size());
        PlatformPurseUserVO first = result.getRecords().get(0);
        assertEquals(100L, first.getAccountId());
        assertEquals(10.0, first.getSettledAmount().getAmount().doubleValue());
        assertEquals("张三", first.getNickname());
        assertEquals("http://head/100.png", first.getHead());
        assertEquals(6.0, first.getBalanceAmount().getAmount().doubleValue());
        // 101 号无已入账分佣记录与账号资料: 缺省 0 与空昵称
        PlatformPurseUserVO second = result.getRecords().get(1);
        assertEquals(101L, second.getAccountId());
        assertEquals(0.0, second.getSettledAmount().getAmount().doubleValue());
        assertNull(second.getNickname());
    }

    @Test
    @DisplayName("账号资料查询失败: 降级为不带昵称, 列表照常返回")
    void accountInfoFailureDegradesGracefully() {
        when(accountPurseRepository.queryPlatformPurseUserPage(any(PlatformPurseUserQuery.class)))
                .thenReturn(accountPage(1, 200L));
        when(cciCommissionApi.listEnteredCommission(eq(PurseEnum.Type.CCI), anyList()))
                .thenReturn(Map.of());
        when(accountApi.accounts(isNull(), anyList()))
                .thenThrow(new RuntimeException("账号服务不可用"));

        Page<PlatformPurseUserVO> result = domain.queryPlatformPurseUserPage(query(PurseEnum.Type.CCI));

        assertEquals(1, result.getRecords().size());
        PlatformPurseUserVO row = result.getRecords().get(0);
        assertEquals(200L, row.getAccountId());
        assertEquals(0.0, row.getSettledAmount().getAmount().doubleValue());
        assertNull(row.getNickname());
        assertNull(row.getHead());
    }
}
