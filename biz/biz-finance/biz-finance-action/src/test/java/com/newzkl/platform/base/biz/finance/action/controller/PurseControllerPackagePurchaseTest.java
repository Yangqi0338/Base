package com.newzkl.platform.base.biz.finance.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.application.pay.service.CashPayService;
import com.newzkl.platform.base.biz.finance.application.purse.service.GoodsSeatService;
import com.newzkl.platform.base.biz.finance.application.purse.service.PurseService;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.PackagePurchaseRecordDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.WithdrawDomain;
import com.newzkl.platform.base.biz.finance.model.purse.req.PackagePurchaseRecordQuery;
import com.newzkl.platform.base.biz.finance.model.purse.vo.PackagePurchaseRecordVO;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * 套餐购买记录查询接口测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("套餐购买记录查询")
class PurseControllerPackagePurchaseTest {

    private static final Long LOGIN_ACCOUNT_ID = 100L;

    @Mock
    private AccountPurseDomain accountPurseDomain;
    @Mock
    private WithdrawDomain withdrawDomain;
    @Mock
    private GoodsSeatService goodsSeatService;
    @Mock
    private CashPayService cashPayService;
    @Mock
    private PackagePurchaseRecordDomain packagePurchaseRecordDomain;
    @Mock
    private PurseService purseService;

    private PurseController purseController;

    private MockedStatic<SecurityUtils> securityUtils;

    @BeforeEach
    void setUp() {
        purseController = new PurseController(accountPurseDomain, withdrawDomain, goodsSeatService, cashPayService,
                packagePurchaseRecordDomain, purseService);
        securityUtils = mockStatic(SecurityUtils.class);
    }

    @AfterEach
    void tearDown() {
        securityUtils.close();
    }

    @Test
    @DisplayName("平台端保留入参账号与客户类型")
    void adminShouldKeepQueryConditions() {
        securityUtils.when(SecurityUtils::getClient).thenReturn(AccountEnum.Client.ADMIN);
        PackagePurchaseRecordQuery query = new PackagePurchaseRecordQuery();
        query.setAccountId(999L);
        Page<PackagePurchaseRecordVO> page = new Page<>(1, 10);
        when(packagePurchaseRecordDomain.queryPage(query)).thenReturn(page);

        PlatformResult<Page<PackagePurchaseRecordVO>> result = purseController.queryPackagePurchaseRecords(query);

        assertSame(page, result.getData());
        assertEquals(999L, query.getAccountId());
        assertNull(query.getAccountType());
    }

    @Test
    @DisplayName("供应商强制当前账号并补客户类型")
    void supplierShouldOverrideAccount() {
        securityUtils.when(SecurityUtils::getClient).thenReturn(AccountEnum.Client.SUPPLIER);
        securityUtils.when(SecurityUtils::getAccountId).thenReturn(LOGIN_ACCOUNT_ID);
        securityUtils.when(SecurityUtils::getIdentity).thenReturn(AccountEnum.Identity.SUPPLIER);
        PackagePurchaseRecordQuery query = new PackagePurchaseRecordQuery();
        query.setAccountId(999L);
        when(packagePurchaseRecordDomain.queryPage(query)).thenReturn(new Page<>(1, 10));

        purseController.queryPackagePurchaseRecords(query);

        assertEquals(LOGIN_ACCOUNT_ID, query.getAccountId());
        assertEquals(PurseEnum.User.SUPPLIER, query.getAccountType());
    }

    @Test
    @DisplayName("渠道商强制当前账号并补客户类型")
    void channelShouldOverrideAccount() {
        securityUtils.when(SecurityUtils::getClient).thenReturn(AccountEnum.Client.CHANNEL);
        securityUtils.when(SecurityUtils::getAccountId).thenReturn(LOGIN_ACCOUNT_ID);
        securityUtils.when(SecurityUtils::getIdentity).thenReturn(AccountEnum.Identity.CHANNEL);
        PackagePurchaseRecordQuery query = new PackagePurchaseRecordQuery();
        when(packagePurchaseRecordDomain.queryPage(query)).thenReturn(new Page<>(1, 10));

        purseController.queryPackagePurchaseRecords(query);

        assertEquals(LOGIN_ACCOUNT_ID, query.getAccountId());
        assertEquals(PurseEnum.User.CHANNEL, query.getAccountType());
    }

    @Test
    @DisplayName("无记录返回空分页")
    void emptyResultShouldPassThrough() {
        securityUtils.when(SecurityUtils::getClient).thenReturn(AccountEnum.Client.ADMIN);
        when(packagePurchaseRecordDomain.queryPage(any())).thenReturn(new Page<>(1, 10));

        PlatformResult<Page<PackagePurchaseRecordVO>> result =
                purseController.queryPackagePurchaseRecords(new PackagePurchaseRecordQuery());

        assertTrue(result.getSuccess());
        assertTrue(result.getData().getRecords().isEmpty());
    }
}
