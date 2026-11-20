package com.newzkl.platform.base.biz.account.application.service;

import com.newzkl.platform.base.biz.account.model.entitlement.res.EntitlementRes;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;

/**
 * 账号权益查询编排
 *
 * @author KC
 */
public interface AccountEntitlementService {

    /**
     * 查询当前账号在指定端与权益场景下的生效权益
     *
     * @param accountId 账号ID
     * @param client    端
     * @param planType  权益场景
     * @return 当前权益, 无生效权益返回 null
     */
    EntitlementRes current(Long accountId, AccountEnum.Client client, PrivilegeEnum.PlanType planType);
}
