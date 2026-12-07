package com.newzkl.platform.base.biz.finance.action.controller;

import com.newzkl.platform.base.biz.finance.application.pay.service.CashPayService;
import com.newzkl.platform.base.biz.finance.application.purse.service.GoodsSeatService;
import com.newzkl.platform.base.biz.finance.application.purse.service.PurseService;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.PackagePurchaseRecordDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.WithdrawDomain;
import com.newzkl.platform.base.biz.finance.model.purse.req.CciCoinWithdrawReq;
import com.newzkl.platform.base.biz.finance.model.purse.res.CciCoinWithdrawRes;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.bind.annotation.PostMapping;

import java.lang.reflect.Method;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.when;

/**
 * CCI币提现接口测试
 *
 * <p>锁定路由与权限声明: POST /purse/cciCoinWithdraw 仅放行 C 端会员;
 * 控制器只做参数接入并委托编排服务</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("CCI币提现接口")
class PurseControllerCciCoinWithdrawTest {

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

    @BeforeEach
    void setUp() {
        purseController = new PurseController(accountPurseDomain, withdrawDomain, goodsSeatService, cashPayService,
                packagePurchaseRecordDomain, purseService);
    }

    @Test
    @DisplayName("路由与权限: POST /purse/cciCoinWithdraw 仅放行 C 端会员")
    void withdrawRouteAndPermissionShouldBeDeclared() throws NoSuchMethodException {
        Method method = PurseController.class.getMethod("cciCoinWithdraw", CciCoinWithdrawReq.class);

        PostMapping postMapping = method.getAnnotation(PostMapping.class);
        assertNotNull(postMapping);
        assertArrayEquals(new String[]{"/cciCoinWithdraw"}, postMapping.value());

        RoleLimit roleLimit = method.getAnnotation(RoleLimit.class);
        assertNotNull(roleLimit);
        assertArrayEquals(new AccountEnum.Client[]{AccountEnum.Client.USER}, roleLimit.client());
    }

    @Test
    @DisplayName("控制器委托编排服务并返回提现结果")
    void withdrawShouldDelegateToPurseService() {
        CciCoinWithdrawReq req = new CciCoinWithdrawReq();
        req.setQuantity(new BigDecimal("1000"));
        req.setBizNo("CW202612070001");
        CciCoinWithdrawRes res = new CciCoinWithdrawRes();
        when(purseService.cciCoinWithdraw(req)).thenReturn(res);

        PlatformResult<CciCoinWithdrawRes> result = purseController.cciCoinWithdraw(req);

        assertSame(res, result.getData());
    }
}
