package com.newzkl.platform.base.biz.finance.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.application.pay.service.CashPayService;
import com.newzkl.platform.base.biz.finance.application.purse.service.GoodsSeatService;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.WithdrawDomain;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordQuery;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseAlterRecordVO;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 动账明细读接口的数据隔离测试
 *
 * <p>{@code /purse/accountMovementDetails} 原先仅在 {@code accountId == null} 时收敛登录账号,
 * 非平台端传他人 accountId 即可越权查询; 现与 {@code /purse/queryAccountPurseAlterRecords}
 * 对齐: 平台端与脉脉通渠道商端可查指定账号, 其余端强制当前账号。纯 JUnit 5 + Mockito(静态 mock SecurityUtils)。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("动账明细数据隔离")
class PurseControllerReadScopeTest {

    private static final Long LOGIN_ACCOUNT_ID = 90001L;
    private static final Long OTHER_ACCOUNT_ID = 123L;

    @Mock
    private AccountPurseDomain accountPurseDomain;
    @Mock
    private WithdrawDomain withdrawDomain;
    @Mock
    private GoodsSeatService goodsSeatService;
    @Mock
    private CashPayService cashPayService;

    @InjectMocks
    private PurseController purseController;

    @Test
    @DisplayName("非平台端: 传他人 accountId 也强制收敛到登录账号")
    void accountMovementDetails_nonAdmin_shouldForceLoginAccount() {
        when(accountPurseDomain.queryAccountPurseAlterRecords(any())).thenReturn(new Page<AccountPurseAlterRecordVO>());

        AccountPurseAlterRecordQuery req = new AccountPurseAlterRecordQuery();
        req.setAccountId(OTHER_ACCOUNT_ID);

        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getClient).thenReturn(AccountEnum.Client.SUPPLIER);
            security.when(SecurityUtils::getAccountId).thenReturn(LOGIN_ACCOUNT_ID);
            security.when(SecurityUtils::getIdentity).thenReturn(AccountEnum.Identity.SUPPLIER);

            purseController.accountMovementDetails(req);
        }

        assertEquals(LOGIN_ACCOUNT_ID, req.getAccountId());
        assertEquals(PurseEnum.User.SUPPLIER, req.getAccountType());
        verify(accountPurseDomain).queryAccountPurseAlterRecords(req);
    }

    @Test
    @DisplayName("平台端: 保留指定 accountId, accountType 为空时不臆造")
    void accountMovementDetails_admin_shouldKeepTargetAccount() {
        when(accountPurseDomain.queryAccountPurseAlterRecords(any())).thenReturn(new Page<AccountPurseAlterRecordVO>());

        AccountPurseAlterRecordQuery req = new AccountPurseAlterRecordQuery();
        req.setAccountId(OTHER_ACCOUNT_ID);

        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getClient).thenReturn(AccountEnum.Client.ADMIN);
            // 平台身份在财务客户类型枚举里无对应值 → getByRole 返回 null, 此时不拼 account_type
            security.when(SecurityUtils::getIdentity).thenReturn(AccountEnum.Identity.PLATFORM);

            purseController.accountMovementDetails(req);
        }

        assertEquals(OTHER_ACCOUNT_ID, req.getAccountId());
        assertEquals(null, req.getAccountType());
        verify(accountPurseDomain).queryAccountPurseAlterRecords(req);
    }

    @Test
    @DisplayName("脉脉通渠道商端: 保留指定 accountId, 可跨账号查询")
    void accountMovementDetails_mmtChannel_shouldKeepTargetAccount() {
        when(accountPurseDomain.queryAccountPurseAlterRecords(any())).thenReturn(new Page<AccountPurseAlterRecordVO>());

        AccountPurseAlterRecordQuery req = new AccountPurseAlterRecordQuery();
        req.setAccountId(OTHER_ACCOUNT_ID);

        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getClient).thenReturn(AccountEnum.Client.MMT_CHANNEL);
            security.when(SecurityUtils::getAccountId).thenReturn(LOGIN_ACCOUNT_ID);
            security.when(SecurityUtils::getIdentity).thenReturn(AccountEnum.Identity.MMT_CHANNEL);

            purseController.accountMovementDetails(req);
        }

        assertEquals(OTHER_ACCOUNT_ID, req.getAccountId());
        verify(accountPurseDomain).queryAccountPurseAlterRecords(req);
    }
}
