package com.newzkl.platform.base.biz.account.action.controller;

import com.newzkl.platform.base.biz.account.application.service.AccountEntitlementService;
import com.newzkl.platform.base.biz.account.model.entitlement.res.EntitlementRes;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.EntitlementFree;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 账号当前权益
 *
 * @author KC
 */
@RestController
@RequestMapping("/account/entitlement")
@RequiredArgsConstructor
@RoleLimit(client = {AccountEnum.Client.SUPPLIER, AccountEnum.Client.CHANNEL, AccountEnum.Client.MMT_CHANNEL})
@FuncPermission(value = "账号权益", client = {AccountEnum.Client.SUPPLIER, AccountEnum.Client.CHANNEL,
        AccountEnum.Client.MMT_CHANNEL})
public class AccountEntitlementController {

    private final AccountEntitlementService accountEntitlementService;

    /**
     * 查询当前账号的生效权益
     *
     * @param planType 权益场景, 默认企业服务
     * @return 当前权益, 无生效权益时 data 为空
     */
    @GetMapping("/current")
    @EntitlementFree
    @FuncPermission(value = "查询当前权益", client = {AccountEnum.Client.SUPPLIER, AccountEnum.Client.CHANNEL,
            AccountEnum.Client.MMT_CHANNEL})
    public PlatformResult<EntitlementRes> current(
            @RequestParam(value = "planType", required = false) PrivilegeEnum.PlanType planType) {
        PrivilegeEnum.PlanType targetPlanType = planType == null
                ? PrivilegeEnum.PlanType.ENTERPRISE_SERVICE : planType;
        return PlatformResult.success(accountEntitlementService.current(SecurityUtils.getAccountId(),
                SecurityUtils.getClient(), targetPlanType));
    }
}
